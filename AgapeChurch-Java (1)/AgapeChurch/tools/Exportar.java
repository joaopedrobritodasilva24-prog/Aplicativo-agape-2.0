import br.nascipradeus.app.Aplicativo;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public final class Exportar {
    public static void main(String[] args) throws Exception {
        String tela = args.length>1 ? args[1] : "home";
        Path destino=Paths.get(args.length>0?args[0]:"AgapeChurch.html");
        Files.write(destino, Aplicativo.gerar(tela).getBytes(StandardCharsets.UTF_8));
        System.out.println(destino.toAbsolutePath());
    }
}
