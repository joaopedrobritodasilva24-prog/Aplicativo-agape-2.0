import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;
import javax.tools.*;
import com.sun.source.util.JavacTask;

/** Compila o núcleo e verifica a sintaxe Java dos projetos móveis, sem baixar dependências. */
public final class Previa {
    static final JavaCompiler JAVAC=ToolProvider.getSystemJavaCompiler();
    static final Path TEMP=Paths.get("build","conferencia");
    static final Path CLASSES=TEMP.resolve("classes");

    static void compilar(List<String> arquivos) {
        List<String> op=new ArrayList<>(Arrays.asList("-encoding","UTF-8","-d",CLASSES.toString()));
        op.addAll(arquivos);
        if(JAVAC.run(null,null,null,op.toArray(new String[0]))!=0)
            throw new IllegalStateException("Compilação falhou.");
    }

    static List<String> fontes(String caminho) throws IOException {
        try(Stream<Path> arqs=Files.walk(Paths.get(caminho))) {
            return arqs.map(Path::toString).filter(p->p.endsWith(".java")).sorted().collect(Collectors.toList());
        }
    }

    static void executar(String classe, String... args) throws Exception {
        try(URLClassLoader loader = new URLClassLoader(new URL[]{CLASSES.toUri().toURL()})) {
            loader.loadClass(classe).getMethod("main",String[].class).invoke(null,(Object)args);
        }
    }

    static void analisar(String projeto) throws IOException {
        DiagnosticCollector<JavaFileObject> diag=new DiagnosticCollector<>();
        try(StandardJavaFileManager fm=JAVAC.getStandardFileManager(diag,null,StandardCharsets.UTF_8)) {
            JavacTask t=(JavacTask)JAVAC.getTask(null,fm,diag,null,null,
                fm.getJavaFileObjectsFromStrings(fontes(projeto+"/src/main/java")));
            t.parse();
            for(Diagnostic<?> d:diag.getDiagnostics())
                if(d.getKind()==Diagnostic.Kind.ERROR) throw new IOException(d.toString());
            System.out.println(projeto+" - sintaxe Java válida. SDK e bibliotecas externos não testados.");
        }
    }

    public static void main(String[] args) throws Exception {
        if(JAVAC==null) throw new IllegalStateException("Use um JDK completo.");
        Files.createDirectories(CLASSES);
        compilar(Collections.singletonList("tools/Empacotar.java"));
        Path gerados=TEMP.resolve("gerados");
        executar("Empacotar","core",gerados.toString());
        List<String> fontes=fontes("core/src");
        fontes.addAll(fontes(gerados.toString()));
        fontes.add("tools/Exportar.java");
        fontes.add("tests/Verificar.java");
        compilar(fontes);
        executar("Verificar");
        analisar("android");
        analisar("ios");
        executar("Exportar","AgapeChurch.html",args.length==0?"home":args[0]);
    }
}
