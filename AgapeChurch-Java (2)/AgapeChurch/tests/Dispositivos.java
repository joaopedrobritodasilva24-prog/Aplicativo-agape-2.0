import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
import static java.nio.charset.StandardCharsets.UTF_8;

/** Usa uma cópia temporária da interface e contas fictícias em uma porta de loopback. */
public class Dispositivos {
    static final HttpClient http=HttpClient.newHttpClient();
    static String origem;
    static int porta;
    record Cliente(String id,String cookie) {}
    static void ok(boolean v,String t) {if(!v) throw new AssertionError(t);}
    static String campo(String json,String nome) {
        Matcher m=Pattern.compile("\""+nome+"\":\"([^\"]+)\"").matcher(json);
        if(!m.find())throw new AssertionError("Ausente "+nome);
        return m.group(1);
    }
    static String ler(String rota) throws Exception {
        var r=http.send(HttpRequest.newBuilder(URI.create(origem+rota)).GET().build(),HttpResponse.BodyHandlers.ofString());
        ok(r.statusCode()==200&&r.headers().firstValue("Cache-Control").orElse("").equals("no-store"),rota);
        return r.body();
    }
    static CompletableFuture<HttpResponse<String>> req(Cliente c,String rota,String dados) {
        var q=HttpRequest.newBuilder(URI.create(origem+"/conta/"+rota)).timeout(Duration.ofSeconds(25))
            .header("Origin",origem).header("X-Agape","1").header("Content-Type","application/x-www-form-urlencoded");
        if(c!=null)q.header("Cookie",c.cookie()).header("X-Agape-Conta",c.id());
        return http.sendAsync(q.POST(HttpRequest.BodyPublishers.ofString(dados)).build(),HttpResponse.BodyHandlers.ofString());
    }
    static String resultado(HttpResponse<String> r) {
        ok(r.statusCode()==200,r.request().uri().getPath()+" retornou "+r.statusCode());
        return r.body();
    }
    static String fazer(Cliente c,String rota,String dados) throws Exception {return resultado(req(c,rota,dados).get());}
    static String dados(Cliente c) throws Exception {return fazer(c,"painel/dados","");}
    static Cliente entrar(String nome,boolean nova) throws Exception {
        boolean adm="adm".equals(nome);
        var r=req(null,nova?"cadastrar":"entrar","lembrar=true&nome="+nome+"&email="+nome+
            (adm?"&senha=adm":"%40example.org&senha=apenas-teste-963")).get();
        return new Cliente(campo(resultado(r),"id"),r.headers().firstValue("Set-Cookie").orElseThrow().split(";")[0]);
    }
    static Process iniciar(Path temp) throws Exception {
        var b=new ProcessBuilder("java","-Dfile.encoding=UTF-8","servidor/Servidor.java").directory(temp.toFile());
        b.environment().keySet().removeIf(k->k.startsWith("AGAPE_"));
        b.environment().put("AGAPE_PORTA",""+porta);
        b.environment().put("AGAPE_DADOS",temp.resolve("dados").toAbsolutePath().toString());
        b.redirectErrorStream(true);
        Process p=b.start();
        String log=new BufferedReader(new InputStreamReader(p.getInputStream(),UTF_8)).readLine();
        if(log==null||!log.contains(origem)) {p.destroyForcibly();throw new AssertionError("Inicialização "+log);}
        return p;
    }
    public static void main(String[] args) throws Exception {
        Path tmp=Files.createTempDirectory("agape-dispositivos-");
        Process processo=null;
        try(ServerSocket s=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"))) {porta=s.getLocalPort();}
        origem="http://127.0.0.1:"+porta;
        try {
            Path pagina=tmp.resolve("AgapeChurch.html");
            Files.copy(Path.of("AgapeChurch.html"),pagina);
            Files.createDirectories(tmp.resolve("servidor/web"));
            Files.copy(Path.of("servidor/Servidor.java"),tmp.resolve("servidor/Servidor.java"));
            try(var itens=Files.list(Path.of("servidor/web"))) {
                for(Path p:itens.toList())Files.copy(p,tmp.resolve(p));
            }
            processo=iniciar(tmp);
            String v=campo(ler("/versao"),"versao");
            ok(ler("/").contains("data-versao-app='"+v+"'")&&ler("/app.webmanifest").contains("standalone")&&
                ler("/sw.js").contains("navigate"),"Interface instalável");
            Cliente adm=entrar("adm",false), um=entrar("primeiro",true), outro=entrar("primeiro",false), dois=entrar("segundo",true);
            ok(!um.cookie().equals(outro.cookie())&&um.id().equals(outro.id()),"Sessões distintas");
            var lista=new ArrayList<Cliente>(List.of(um,outro,dois));
            for(int i=0;i<9;i++)lista.add(entrar("conta"+i,true));
            var esperas=new ArrayList<CompletableFuture<HttpResponse<String>>>();
            String rev=campo(dados(um),"versao");
            for(Cliente c:lista)esperas.add(req(c,"painel/esperar","versao="+rev));
            Thread.sleep(250);
            ok(esperas.stream().noneMatch(Future::isDone),"Manter escutas sem bloquear a publicação");
            String post="id=trilhas-1&area=trilhas&titulo=Curso+em+grupo";
            fazer(adm,"painel/publicar",post);
            for(var f:esperas)ok(!rev.equals(campo(resultado(f.get(6,TimeUnit.SECONDS)),"versao")),"Atualização em todos");
            var clientes=lista.stream().map(c->req(c,"painel/dados","")).toList();
            for(var f:clientes)ok(resultado(f.get()).contains("Curso em grupo"),"Receber conteúdo");
            ok(v.equals(campo(ler("/versao"),"versao")),"Post não muda a versão do aplicativo");
            String item=campo(dados(adm),"quando");
            var x=req(adm,"painel/publicar",post+"+A&versaoItem="+item);
            var y=req(adm,"painel/publicar",post+"+B&versaoItem="+item);
            ok(Set.of(x.get().statusCode(),y.get().statusCode()).equals(Set.of(200,409)),"Bloquear edição desatualizada");
            var a=req(um,"painel/escolher","tipo=f&itens=uncao&ativo=1");
            var b=req(outro,"painel/escolher","tipo=l&itens=0,1&ativo=1");
            resultado(a.get());resultado(b.get());
            ok(dados(outro).contains("f.uncao")&&dados(um).contains("l.0")&&!dados(dois).contains("f.uncao"),"Privacidade");
            fazer(um,"painel/escolher","tipo=b&itens=NVI:JHN:3&ativo=1");
            fazer(outro,"painel/escolher","tipo=b&itens=NVT:PSA:23&ativo=1");
            String leitura=dados(um);
            ok(leitura.contains("b.NVT:PSA:23")&&!leitura.contains("b.NVI:JHN:3")&&!dados(dois).contains("b.NVT:PSA:23"),"Só a última leitura, privada");
            var todos=lista.stream().map(c->req(c,"painel/escolher","tipo=c&itens=0&ativo=1")).toList();
            for(var f:todos)resultado(f.get());
            ok(dados(um).contains("\"totais\":{\"0\":11}"),"Duas sessões da mesma conta contam uma vez");
            String antes=campo(dados(dois),"versao");
            var notificar=req(dois,"painel/esperar","versao="+antes);
            String dia=LocalDate.now(ZoneId.of("America/Sao_Paulo")).plusDays(2).toString();
            String id=campo(fazer(um,"discipulado/marcar","para="+dois.id()+"&horario="+dia+"T19:30"),"id");
            ok(!campo(resultado(notificar.get(5,TimeUnit.SECONDS)),"versao").equals(antes),"Notificar discipulador");
            var resposta=req(outro,"painel/esperar","versao="+campo(dados(outro),"versao"));
            fazer(dois,"discipulado/responder","estado=aceito&id="+id);
            resultado(resposta.get(5,TimeUnit.SECONDS));
            ok(fazer(outro,"discipulado/listar","").contains("aceito"),"Responder para outra sessão");
            String html=Files.readString(pagina);
            Files.writeString(pagina,"arquivo incompleto");
            Thread.sleep(3400);
            ok(v.equals(campo(ler("/versao"),"versao")),"Conservar a última versão válida");
            Files.writeString(pagina,html.replace("</head>","<!-- versão de teste --></head>"));
            for(int i=0;i<20&&v.equals(campo(ler("/versao"),"versao"));i++)Thread.sleep(300);
            String nova=campo(ler("/versao"),"versao");
            ok(!nova.equals(v)&&ler("/").contains(nova),"Versão atualizada sem reiniciar");
            processo.destroy();processo.waitFor();processo=iniciar(tmp);
            ok(campo(ler("/versao"),"versao").equals(nova),"Reiniciar sem avisar atualização duplicada");
            ok(dados(um).contains("f.uncao")&&dados(outro).contains("Curso em grupo")&&dados(dois).contains("\"0\":11"),"Persistência");
            ok(req(um,"sair","").get().statusCode()==204,"Sessão encerrada");
            ok(req(um,"painel/dados","").get().statusCode()==401&&dados(outro).contains("l.1"),"Sair de só um aparelho");
            System.out.println("OK - 12 sessões simultâneas, administração, privacidade, convites, atualização e persistência.");
        } finally {
            if(processo!=null) {processo.destroy();processo.waitFor();}
            try(var itens=Files.walk(tmp)) {for(Path p:itens.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}
        }
    }
}
