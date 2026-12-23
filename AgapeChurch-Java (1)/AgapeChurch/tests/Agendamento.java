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

/** Teste de integração. O serviço e o receptor de e-mails ficam exclusivamente em 127.0.0.1. */
public class Agendamento {
    record Conta(String id,String cookie,String memoria) {}
    record Envio(String corpo,String chave) {}
    static String url;
    static final HttpClient HTTP=HttpClient.newHttpClient();
    static final BlockingQueue<Envio> emails=new LinkedBlockingQueue<>();
    static int verificacoes;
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
        b.environment().put("AGAPE_EMAIL_DE","Teste <app@example.org>");
        b.environment().put("AGAPE_RESEND_API_KEY","apenas-teste-local");
        b.redirectErrorStream(true);
        Process p=b.start();
        try {
            String inicio=new BufferedReader(new InputStreamReader(p.getInputStream(),UTF_8)).readLine();
            verificar(inicio!=null&&inicio.contains(url),"Não iniciou. "+inicio);
            return p;
        } catch(Throwable e) {p.destroyForcibly(); throw e;}
    }
    public static void main(String[] args) throws Exception {
        Path tmp=Files.createTempDirectory("teste-discipulado-");
        var receptor=HttpServer.create(new InetSocketAddress("127.0.0.1",0),8);
        receptor.createContext("/emails",x->{
            try {
                if(!"Bearer apenas-teste-local".equals(x.getRequestHeaders().getFirst("Authorization"))) {
                    x.sendResponseHeaders(401,-1);return;
                }
                emails.add(new Envio(new String(x.getRequestBody().readAllBytes(),UTF_8),
                    x.getRequestHeaders().getFirst("Idempotency-Key")));
                x.sendResponseHeaders(200,-1);
            } finally {x.close();}
        });
        receptor.start();
        Process p=null;
        try {
            String fonte=Files.readString(Path.of("servidor","Servidor.java"));
            String local="http://127.0.0.1:"+receptor.getAddress().getPort()+"/emails";
            String teste=fonte.replace("https://api.resend.com/emails",local);
            verificar(teste.contains(local)&&!teste.contains("api.resend.com"),"Provedor de teste");
            Files.writeString(tmp.resolve("Servidor.java"),teste);
            p=iniciar(tmp);
            Conta a=cadastrar("Ana Teste","ana",true),j=cadastrar("João Pedro Brito","joao",false),
                terceiro=cadastrar("Terceira pessoa","outra",true);
            d(null,"listar","",401);
            d(new Conta(j.id,a.cookie,""),"listar","",401);
            for(String termo:List.of("Jo","Joa","Joao","jo%C3%A3o","PEDRO")) {
                String r=d(a,"buscar","q="+termo,200);
                verificar(r.contains("João Pedro Brito")&&campo(r,"id").equals(j.id)&&!r.contains("@")&&!r.contains("email"),"Busca");
            }
            verificar(d(j,"buscar","q=joao",200).equals("[]"),"Exclusão do próprio nome");
            String dia=LocalDate.now(ZoneId.of("America/Sao_Paulo")).plusDays(3).toString();
            String dados="para="+j.id+"&horario="+dia+"T19:30";
            d(j,"marcar",dados,400);
            d(a,"marcar","para="+j.id+"&horario=2010-01-01T12:00",400);
            d(a,"marcar","para="+j.id+"&horario=2030-02-30T19:00",400);
            String primeiro=campo(d(a,"marcar",dados,200),"id");
            d(a,"marcar",dados,409);
            verificar(d(terceiro,"listar","",200).equals("[]"),"Consulta privada");
            String aceitar="id="+primeiro+"&estado=aceito";
            d(a,"responder",aceitar,403);
            d(terceiro,"responder",aceitar,403);
            d(terceiro,"ler","id="+primeiro,404);
            verificar(d(j,"listar","",200).contains("\"recebido\":true"),"Recebeu");
            verificar(d(j,"ler-todos","",200).contains("\"leu\":true"),"Ler todos");
            d(j,"responder",aceitar,200);
            d(j,"responder","id="+primeiro+"&estado=recusado",409);
            d(terceiro,"marcar",dados,409);
            String retorno=d(a,"listar","",200);
            verificar(retorno.contains("\"estado\":\"aceito\"")&&retorno.contains("\"leu\":false"),"Retorno positivo");
            d(a,"ler","id="+primeiro,200);
            d(a,"marcar",dados.replace("19:30","20:00"),200);
            String segundo=campo(d(j,"listar","",200).split("\\},\\{")[1],"id");
            d(j,"responder","id="+segundo+"&estado=recusado",200);
            verificar(d(a,"listar","",200).contains("\"estado\":\"recusado\""),"Retorno negativo");
            Set<String> chaves=new HashSet<>();
            for(int i=0;i<2;i++) {
                Envio e=emails.poll(14,TimeUnit.SECONDS);
                verificar(e!=null&&e.corpo.contains("\"to\":[\"ana@example.org\"]")&&e.corpo.contains("João Pedro Brito"),"Destinatário");
                verificar(chaves.add(e.chave),"Uma mensagem por resposta");
                String data=LocalDate.parse(dia).format(DateTimeFormatter.ofPattern("dd/MM/uuuu"));
                verificar(e.corpo.contains(data)&&((e.chave.equals("discipulado-"+primeiro)&&e.corpo.contains("aceitou")&&e.corpo.contains("19:30"))
                    ||(e.chave.equals("discipulado-"+segundo)&&e.corpo.contains("recusou")&&e.corpo.contains("20:00"))),"Conteúdo");
            }
            post("sair",j,"",204);
            d(j,"listar","",401);
            p.destroy();p.waitFor();
            p=iniciar(tmp);
            String reaberto=d(a,"listar","",200);
            verificar(reaberto.contains(primeiro)&&reaberto.contains(segundo),"Agendamentos persistidos");
            verificar(emails.poll(3,TimeUnit.SECONDS)==null,"Sem reenvio");
            System.out.println("OK - "+verificacoes+" verificações de discipulado e e-mails simulados.");
        } finally {
            receptor.stop(0);
            if(p!=null) {p.destroy();p.waitFor();}
            try(var lista=Files.walk(tmp)) {
                for(Path f:lista.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(f);
            }
        }
    }
}
