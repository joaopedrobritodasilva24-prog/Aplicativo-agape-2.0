import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/** Executado no computador de desenvolvimento. Cada arquivo é incluído uma única vez. */
public final class Empacotar {
    static void escrever(PrintWriter out, String s) {
        for (int i=0; i<s.length(); i+=12000) {
            String parte = s.substring(i, Math.min(i+12000,s.length()))
                .replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r");
            out.println("s.append(\""+parte+"\");");
        }
    }

    public static void main(String[] args) throws IOException {
        Path raiz=Paths.get(args[0]);
        Path destino=Paths.get(args[1],"br/nascipradeus/app/Recursos.java");
        Files.createDirectories(destino.getParent());
        try (PrintWriter out=new PrintWriter(Files.newBufferedWriter(destino,StandardCharsets.UTF_8))) {
            out.println("package br.nascipradeus.app;\nfinal class Recursos {");
            out.println("static void favicon(StringBuilder s){");
            String logo=Base64.getEncoder().encodeToString(Files.readAllBytes(raiz.resolve("media/logo.webp")));
            escrever(out,"<link rel='icon' type='image/webp' href='data:image/webp;base64,"+logo+"'>");
            out.println("}\nstatic void estilos(StringBuilder s){");
            try(Stream<Path> arquivos=Files.list(raiz.resolve("media"))) {
                for(Path p: (Iterable<Path>)arquivos.sorted()::iterator) {
                    String nome=p.getFileName().toString();
                    if (!nome.endsWith(".jpg") && !nome.endsWith(".webp") && !nome.endsWith(".ttf")) continue;
                    String dados=Base64.getEncoder().encodeToString(Files.readAllBytes(p));
                    if (!nome.endsWith(".ttf")) {
                        String formato=nome.endsWith(".webp")?"webp":"jpeg";
                        String id=nome.substring(0,nome.lastIndexOf('.'));
                        escrever(out,".im-"+id+"{background-image:url(data:image/"+formato+";base64,"+dados+")}\n");
                    } else {
                        int peso=nome.contains("700")?700:400;
                        escrever(out,"@font-face{font-family:DM;font-style:normal;font-weight:"+peso
                            +";src:url(data:font/ttf;base64,"+dados+") format('truetype')}\n");
                    }
                }
            }
            String licenca=new String(Files.readAllBytes(raiz.resolve("media").resolve("OFL.txt")),StandardCharsets.UTF_8);
            escrever(out,"/*"+licenca.replace("*/","* /")+"*/\n");
            escrever(out, texto(raiz,"app.css"));
            out.println("}\nstatic void icones(StringBuilder s){");
            escrever(out,texto(raiz,"icones.svg"));
            out.println("}\nstatic void interacoes(StringBuilder s){");
            escrever(out,texto(raiz,"acesso.js")+"\n");
            escrever(out,texto(raiz,"atualizacao.js")+"\n");
            escrever(out,texto(raiz,"discipulado.js")+"\n");
            escrever(out,texto(raiz,"catalogo.js")+"\n");
            escrever(out,texto(raiz,"biblia.js")+"\n");
            escrever(out,texto(raiz,"administracao.js")+"\n");
            escrever(out,texto(raiz,"toque.js"));
            out.println("}\n}");
            if (out.checkError()) throw new IOException("Falha ao empacotar recursos");
        }
    }

    private static String texto(Path raiz, String nome) throws IOException {
        return new String(Files.readAllBytes(raiz.resolve("ui").resolve(nome)),StandardCharsets.UTF_8);
    }
}
