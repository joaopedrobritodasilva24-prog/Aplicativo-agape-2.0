import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;

/** Inicia o serviço em uma porta local e testa clientes independentes com dados descartáveis. */
public final class Contas {
    static final HttpClient cliente=HttpClient.newHttpClient();
    static String origem;
    static int verificacoes;
    static void conferir(boolean ok,String motivo) {
        if(!ok) throw new AssertionError(motivo);
        verificacoes++;
    }
    static HttpResponse<String> enviar(String rota,String cookie,String campos,int status) throws Exception {
        var req=HttpRequest.newBuilder(URI.create(origem+"/conta/"+rota))
            .timeout(Duration.ofSeconds(20)).header("Origin",origem).header("X-Agape","1")
            .header("Content-Type","application/x-www-form-urlencoded");
        if(cookie!=null) req.header("Cookie",cookie);
        var r=cliente.send(req.POST(HttpRequest.BodyPublishers.ofString(campos)).build(),HttpResponse.BodyHandlers.ofString());
        conferir(r.statusCode()==status,rota+" retornou "+r.statusCode());
        return r;
    }
    static String lembrar(String rota,String campos,String nome) throws Exception {
        var r=enviar(rota,null,campos+"&lembrar=true",200);
        String c=r.headers().firstValue("Set-Cookie").orElseThrow();
        conferir(c.contains("HttpOnly") && c.contains("SameSite=Strict") && c.contains("Max-Age=2592000"),"Duração");
        conferir(r.body().contains(nome) && !r.body().contains("senha"),"Dados retornados");
        return c.split(";")[0];
    }
    static Process iniciar(Path dados,int porta) throws Exception {
        var b=new ProcessBuilder("java","-Dfile.encoding=UTF-8","servidor/Servidor.java");
        b.environment().put("AGAPE_DADOS",dados.toString());
        b.environment().put("AGAPE_PORTA",""+porta);
        b.environment().remove("AGAPE_ORIGEM");
        b.redirectErrorStream(true);
        Process p=b.start();
        try {
            String inicio=new BufferedReader(new InputStreamReader(p.getInputStream(),UTF_8)).readLine();
            if(inicio==null || !inicio.contains(origem)) throw new IOException("Serviço indisponível. "+inicio);
            return p;
        } catch(Exception e) {p.destroyForcibly();throw e;}
    }
    public static void main(String[] args) throws Exception {
        int porta;
        try(ServerSocket s=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"))) {porta=s.getLocalPort();}
        origem="http://127.0.0.1:"+porta;
        Path dados=Files.createTempDirectory("agape-teste-");
        Process servidor=null;
        try {
            servidor=iniciar(dados,porta);
            var tela=cliente.send(HttpRequest.newBuilder(URI.create(origem+"/")).GET().build(),HttpResponse.BodyHandlers.ofString());
            conferir(tela.body().contains("data-acesso='servidor'"),"Modo incorreto");
            String senha=UUID.randomUUID().toString();
            String a="email=A%40example.org&nome=Jo%C3%A3o&senha="+senha;
            String b="email=b%40example.org&nome=Ana&senha="+UUID.randomUUID();
            enviar("sessao",null,"",204);
            String um=lembrar("cadastrar",a,"João");
            String dois=lembrar("cadastrar",b,"Ana");
            enviar("cadastrar",null,a.replace("A%40","a%40"),409);
            enviar("entrar",null,a+"x",401);
            enviar("entrar",null,b.replace("example","invalido"),401);
            String outro=lembrar("entrar",a.replace("A%40","a%40"),"João");
            conferir(!outro.equals(um),"Sessões devem ser independentes");
            enviar("sair",um,"",204);
            enviar("sessao",um,"",204);
            conferir(enviar("sessao",outro,"",200).body().contains("João"),"Outro aparelho");
            conferir(enviar("sessao",dois,"",200).body().contains("Ana"),"Outra conta");
            String limpar=enviar("entrar",dois,b+"&lembrar=false",200).headers().firstValue("Set-Cookie").orElseThrow();
            conferir(limpar.contains("Max-Age=0"),"Opção desmarcada");
            enviar("sessao",dois,"",204);
            servidor.destroy();servidor.waitFor();
            servidor=iniciar(dados,porta);
            conferir(enviar("sessao",outro,"",200).body().contains("João"),"Persistência");
            enviar("sair",outro,"",204);
            try(var lista=Files.list(dados.resolve("contas"))) {
                for(Path f:lista.toList()) conferir(!Files.readString(f).contains(senha),"Senha em disco");
            }
            System.out.println("OK - "+verificacoes+" verificações de contas.");
        } finally {
            if(servidor!=null) {servidor.destroy();servidor.waitFor();}
            try(var lista=Files.walk(dados)) {
                for(Path f:lista.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(f);
            }
        }
    }
}
