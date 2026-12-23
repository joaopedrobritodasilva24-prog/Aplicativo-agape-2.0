import br.nascipradeus.app.Aplicativo;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public final class Exportar {
    public static void main(String[] args) throws Exception {
        String tela = args.length>1 ? args[1] : "home";
        Path destino=Paths.get(args.length>0?args[0]:"AgapeChurch.html");
        Path temp=Files.createTempFile(destino.toAbsolutePath().getParent(),"agape-",".tmp");
        try {
            Files.write(temp,Aplicativo.gerar(tela).getBytes(StandardCharsets.UTF_8));
            try {Files.move(temp,destino,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(temp,destino,StandardCopyOption.REPLACE_EXISTING);}
        } finally {Files.deleteIfExists(temp);}
        System.out.println(destino.toAbsolutePath());
    }
}
