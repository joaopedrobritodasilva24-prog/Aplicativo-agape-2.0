import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
import static java.nio.charset.StandardCharsets.UTF_8;

/** Testes da conta adm em servidor local descartável, sem enviar mensagens reais. */
public class Administracao {
    record Conta(String id,String cookie,String memoria) {}

    static String url;
    static final HttpClient HTTP=HttpClient.newHttpClient();

    static volatile int verificacoes;
    static void verificar(boolean cond,String motivo) {
        if(!cond) throw new AssertionError(motivo);
        verificacoes++;
    }
    static String campo(String json,String nome) {
        Matcher m=Pattern.compile("\""+nome+"\":\"([^\"]+)\"").matcher(json);
        if(!m.find()) throw new AssertionError("Campo ausente "+nome);
        return m.group(1);
    }
    static HttpResponse<String> post(String rota,Conta c,String campos,int status) throws Exception {
        var b=HttpRequest.newBuilder(URI.create(url+"/conta/"+rota)).header("Origin",url)
            .header("X-Agape","1").header("Content-Type","application/x-www-form-urlencoded")
            .timeout(Duration.ofSeconds(10));
        if(c!=null) {
            b.header("X-Agape-Conta",c.id);
            if(!c.cookie.isEmpty()) b.header("Cookie",c.cookie);
            if(!c.memoria.isEmpty()) b.header("X-Agape-Sessao",c.memoria);
        }
        var r=HTTP.send(b.POST(HttpRequest.BodyPublishers.ofString(campos)).build(),HttpResponse.BodyHandlers.ofString());
        verificar(r.statusCode()==status,rota+" esperava "+status+" e recebeu "+r.statusCode()+" "+r.body());
        return r;
    }
    static Conta cadastrar(String nome,String email,boolean lembrar) throws Exception {
        var r=post("cadastrar",null,"nome="+URLEncoder.encode(nome,UTF_8)+"&email="+email+
            "%40example.org&senha="+UUID.randomUUID()+"&lembrar="+lembrar,200);
        String cookie=lembrar?r.headers().firstValue("Set-Cookie").orElseThrow().split(";")[0]:"";
        return new Conta(campo(r.body(),"id"),cookie,r.headers().firstValue("X-Agape-Sessao").orElse(""));
    }
    static String d(Conta c,String rota,String dados,int status) throws Exception {
        return post("discipulado/"+rota,c,dados,status).body();
    }
    static Process iniciar(Path tmp) throws Exception {
        int porta;
        try(ServerSocket s=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"))) {porta=s.getLocalPort();}
        url="http://127.0.0.1:"+porta;
        var b=new ProcessBuilder("java","-Dfile.encoding=UTF-8",tmp.resolve("Servidor.java").toString());
        b.environment().put("AGAPE_PORTA",""+porta);
        b.environment().remove("AGAPE_ORIGEM");
        b.environment().put("AGAPE_DADOS",tmp.resolve("contas-teste").toString());
        for(String k:List.of("AGAPE_EMAIL_DE","AGAPE_RESEND_API_KEY","AGAPE_SENHA_ADM")) b.environment().remove(k);
        b.redirectErrorStream(true);
        Process p=b.start();
        try {
            String inicio=new BufferedReader(new InputStreamReader(p.getInputStream(),UTF_8)).readLine();
            verificar(inicio!=null&&inicio.contains(url),"Não iniciou. "+inicio);
            return p;
        } catch(Throwable e) {p.destroyForcibly(); throw e;}
    }

    static Conta entrar(String login,String senha) throws Exception {
        var r=post("entrar",null,"email="+login+"&senha="+senha+"&lembrar=true",200);
        verificar(r.body().contains("\"admin\":true")==login.equals("adm"),"Papel da conta");
        return new Conta(campo(r.body(),"id"),r.headers().firstValue("Set-Cookie").orElseThrow().split(";")[0],"");
    }
    static String adm(Conta c,String acao,String dados,int status) throws Exception {
        return post("painel/"+acao,c,dados,status).body();
    }
    static String consultar(Conta c) throws Exception {return adm(c,"dados","",200);}
    public static void main(String[] args) throws Exception {
        Path tmp=Files.createTempDirectory("teste-administracao-");
        Process p=null;
        try {
            Files.copy(Path.of("servidor","Servidor.java"),tmp.resolve("Servidor.java"));
            p=iniciar(tmp);
            post("entrar",null,"email=adm&senha=incorreta",401);
            post("cadastrar",null,"email=adm&nome=Administrador&senha=umaSenhaForte",400);
            Conta a=entrar("adm","adm");
            Conta m=cadastrar("Administrador","teste",true);
            String nova="nome=Pessoa&email=outra%40example.org&senha=teste-de-conta";
            adm(a,"adicionar",nova,200);adm(a,"adicionar",nova,400);
            Conta n=entrar("outra%40example.org","teste-de-conta");
            String lista=consultar(a);
            verificar(lista.contains(n.id)&&lista.contains(m.id)&&!lista.contains("verificador")&&!lista.contains("salSenha"),"Contas visíveis");
            verificar(!consultar(m).contains("pessoas"),"Privacidade");
            for(String rota:List.of("adicionar","remover","editar","presenca","publicar","arquivar","excluir")) adm(m,rota,"admin=true",403);
            adm(null,"dados","",401);
            adm(new Conta(a.id,m.cookie,""),"publicar","",401);
            adm(a,"remover","id="+a.id+"&email=adm",400);
            String form="id=trilhas-0&area=trilhas&titulo=Estudo&texto=Linha%0ANova";
            adm(a,"publicar",form+"&link=javascript%3Aalert",400);
            String v=campo(consultar(m),"versao");
            var abertura=CompletableFuture.supplyAsync(()->{
                try {return adm(m,"esperar","versao="+v,200);}catch(Exception e){throw new CompletionException(e);}
            });
            Thread.sleep(220);
            verificar(!abertura.isDone(),"A espera deve ser mantida até a atualização");
            adm(a,"publicar",form+"&link=https%3A%2F%2Fexample.org%2Fcurso.mp4",200);
            verificar(!campo(abertura.get(3,TimeUnit.SECONDS),"versao").equals(v),"Atualização ao publicar");
            String dados=consultar(n);
            verificar(dados.contains("curso.mp4")&&dados.contains("Linha\\nNova"),"Conteúdo atualizado para outro membro");
            adm(a,"publicar",form,409);
            adm(a,"publicar",form+"&oculto=1&versaoItem="+campo(dados,"quando"),200);
            verificar(!consultar(m).contains("Estudo"),"Conteúdo oculto não incluído na resposta");
            adm(a,"publicar",form+"&removido=1&versaoItem="+campo(consultar(a),"quando"),200);
            verificar(consultar(m).contains("removido"),"Remoção");
            adm(m,"enviar","tipo=oracao&titulo=Tema&texto=Pedido+privado",200);
            verificar(!consultar(n).contains("privado")&&consultar(a).contains("Pedido privado"),"Caixa de mensagens");
            String dia=LocalDate.now(ZoneId.of("America/Sao_Paulo")).plusDays(3).toString();
            String convite=campo(d(m,"marcar","para="+n.id+"&horario="+dia+"T19:30",200),"id");
            verificar(consultar(a).contains("pendente"),"Convite");
            d(n,"responder","id="+convite+"&estado=aceito",200);
            verificar(consultar(a).contains("aceito")&&!consultar(m).contains("aceito"),"Situação privada no painel");
            adm(a,"presenca","id="+convite+"&valor=sim",400);
            adm(a,"editar","id="+n.id+"&nome=Ana&email=outra%40example.org",200);
            verificar(d(m,"listar","",200).contains("Ana"),"Nome atualizado sem perder agendamento");
            adm(a,"editar","id="+n.id+"&nome=Ana&email=nova%40example.org&senha=outra-senha",200);
            adm(n,"dados","",401);
            Conta ana=entrar("nova%40example.org","outra-senha");
            verificar(ana.id.equals(n.id),"Identidade estável");
            p.destroy();p.waitFor();
            Path arquivo=tmp.resolve("contas-teste/discipulados/"+convite+".properties");
            Properties props=new Properties();
            try(var in=Files.newInputStream(arquivo)){props.load(in);}
            props.setProperty("quando",Long.toString(System.currentTimeMillis()-50000));
            try(var out=Files.newOutputStream(arquivo)){props.store(out,null);}
            p=iniciar(tmp);
            adm(a,"presenca","id="+convite+"&valor=sim",200);
            verificar(consultar(a).contains("\"presenca\":\"sim\""),"Presença registrada");
            verificar(consultar(ana).contains("removido"),"Persistência");
            adm(a,"remover","id="+ana.id+"&email=invalido",400);
            adm(a,"remover","id="+ana.id+"&email=nova%40example.org",200);
            adm(ana,"dados","",401);
            verificar(!consultar(a).contains(ana.id)&&d(m,"listar","",200).equals("[]"),"Remoção de conta e convites");
            post("entrar",null,"email=nova%40example.org&senha=outra-senha",401);
            Conta outra=cadastrar("Nova","nova",true);
            verificar(!outra.id.equals(ana.id),"Sem herança da conta antiga");
            adm(ana,"dados","",401);
            System.out.println("OK - "+verificacoes+" verificações de administração e sincronização.");
        } finally {
            if(p!=null){p.destroy();p.waitFor();}
            try(var lista=Files.walk(tmp)) {for(Path f:lista.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(f);}
        }
    }
}
