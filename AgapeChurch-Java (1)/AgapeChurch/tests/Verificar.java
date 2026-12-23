import br.nascipradeus.app.Aplicativo;
import java.util.*;
import java.util.regex.*;
public class Verificar {
    public static void main(String[] args) {
        String pagina=Aplicativo.gerar("home");
        if (!pagina.contains("data-inicio='home'")) throw new AssertionError("Entrada");
        if (!pagina.contains("id='acesso'") || !pagina.contains("Manter conectado") ||
            !pagina.contains("<title>Ágape Church</title>") || !pagina.contains("data:image/webp;base64,"))
            throw new AssertionError("Identificação e marca");
        if (Pattern.compile("nasci pra deus|nasci parking|naci pra deus",Pattern.CASE_INSENSITIVE)
                .matcher(pagina).find()) throw new AssertionError("Nome anterior");
        Matcher cursos=Pattern.compile("data-curso='([^']+)'").matcher(pagina);
        for (String c : new String[]{"Tadel","Espresso","EDD"})
            if (!cursos.find() || !c.equals(cursos.group(1))) throw new AssertionError("Curso "+c);
        if(cursos.find()) throw new AssertionError("Curso a mais");
        Set<String> telas=new HashSet<>();
        Matcher m=Pattern.compile("<section [^>]*id='([a-z]+)'").matcher(pagina);
        while(m.find()) if(!telas.add(m.group(1))) throw new AssertionError("Tela duplicada");
        if(telas.size()!=29) throw new AssertionError("Telas encontradas "+telas);
        m=Pattern.compile("data-(?:go|nav|busca)='([^']+)'").matcher(pagina);
        while(m.find()) if(!telas.contains(m.group(1))) throw new AssertionError(m.group(1));
        m=Pattern.compile("class='arte im-([^']+)'").matcher(pagina);
        while(m.find()) if(!pagina.contains(".im-"+m.group(1)+"{background-image:")) throw new AssertionError(m.group(1));
        m=Pattern.compile("<use href='#([^']+)'").matcher(pagina);
        while(m.find()) if(!pagina.contains("id=\""+m.group(1)+"\"")) throw new AssertionError(m.group(1));
        if(!Aplicativo.gerar("notas").contains("data-inicio='notas'")) throw new AssertionError("Notas");
        if(!Aplicativo.gerar("desconhecida").contains("data-inicio='home'")) throw new AssertionError("Rota inválida");
        System.out.println("OK - "+telas.size()+" telas. Destinos, imagens e ícones encontrados.");
    }
}
