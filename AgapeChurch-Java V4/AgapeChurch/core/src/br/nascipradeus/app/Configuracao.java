package br.nascipradeus.app;

public final class Configuracao {
    private Configuracao() {}

    // Vazio para uso local. Para contas compartilhadas, informe a raiz HTTPS do servidor.
    public static final String SERVIDOR = "";

    // Um link HTTPS direto de vídeo ou do YouTube por curso.
    static final String[][] CURSOS = {
        {"Tadel", ""},
        {"Espresso", ""},
        {"EDD", ""}
    };

    public static String endereco() {
        String url=SERVIDOR.trim();
        if(!url.isEmpty() && !url.startsWith("https://"))
            throw new IllegalArgumentException("O servidor precisa usar HTTPS.");
        return url;
    }
}
