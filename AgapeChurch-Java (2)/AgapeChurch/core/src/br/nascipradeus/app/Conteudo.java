package br.nascipradeus.app;

final class Conteudo extends Vista {
    static String trilhas() {
        StringBuilder s=new StringBuilder(superior("Trilhas")+"<div class='pad'><div class='linha apresentacao'>"
            +"<b>Trilhas disponíveis</b>"+botao("disabled","","Ver todas")+"</div>");
        for(String[] curso : Configuracao.CURSOS) {
            String url=curso[1].trim().replace("&","&amp;").replace("'","&#39;").replace("<","&lt;");
            String dados="data-curso='"+curso[0]+"' data-video='"+url+"'";
            s.append(botao(dados,"linha cartao trilha","<div class='semimg'>"+icone("triangulo")+"</div>"
                +"<b>"+curso[0]+"</b><span>Assistir "+icone("seta")+"</span>"));
        }
        return s.append("</div>").toString();
    }
    static String aula() {
        return superior("<span id='titulo-curso'></span>")+"<div id='reprodutor' hidden></div>"
            +vazio("filmadora","Vídeo ainda não disponível.");
    }
    static String aoVivo() {
        return topo("Ao vivo")+arte("tv","Ágape Church Tv. Bem-vindos à família Ágape Church")+
          "<h2>Próximas transmissões</h2>"+vazio("filmadora","Sua igreja ainda não cadastrou<br>a agenda de transmissões.");
    }
    static String biblia() {
        String[] versiculos={
            "No princípio criou Deus o céu e a terra.",
            "E a terra era sem forma e vazia; e havia trevas sobre a face do abismo. E o Espírito de Deus se movia sobre a face das águas.",
            "E disse Deus: Haja luz; e houve luz.",
            "E viu Deus a luz, que isto era bom; e Deus separou a luz das trevas.",
            "E chamou Deus à luz Dia, e às trevas ele chamou Noite. E houve a tarde e a manhã, o primeiro dia.",
            "E disse Deus: Haja um firmamento no meio das águas, e deixe que separe as águas das águas.",
            "E fez Deus o firmamento, e separou as águas que estavam debaixo do firmamento das águas que estavam acima do firmamento. E assim foi.",
            "E Deus chamou ao firmamento Céu. E houve a tarde e a manhã, o segundo dia.",
            "E disse Deus: Deixe as águas sob o céu em um lugar, e apareça o solo seco. E assim foi."
        };
        String acoes=botao("data-fonte='-1' aria-label='Diminuir fonte'","acao","Aa−")
            +botao("data-fonte='1' aria-label='Aumentar fonte'","acao","Aa+")
            +acao("atualizar","Atualizar","id='b-atualizar' hidden")+acao("lua","Modo noturno","data-noite aria-pressed='false'");
        String leitor="<div class='b-versoes' role='group' aria-label='Versão da Bíblia'>"
            +botao("data-versao='NVT' aria-pressed='true'","","NVT")
            +botao("data-versao='NVI' aria-pressed='false'","","NVI")
            +botao("data-versao='igreja' aria-pressed='false'","","Igreja")
            +"</div><div id='b-online'><p id='b-edicao'></p>"
            +"<div class='b-escolhas'><label>Livro<select id='b-livro'></select></label>"
            +"<label>Capítulo<select id='b-capitulo'></select></label></div>"
            +"<div class='b-navegar'>"+acao("esq","Capítulo anterior","id='b-anterior'")
            +"<a class='principal' id='b-ler' target='_blank' rel='noopener noreferrer'>"
            +icone("livro")+"<span></span></a>"+acao("dir","Próximo capítulo","id='b-proximo'")+"</div>"
            +"<p role='status' id='b-status'></p>"
            +"<div id='b-indice'><h2></h2><div class='b-grade'></div></div>"
            +"<article id='b-leitura' hidden><h1></h1><div id='b-versos'></div><footer></footer></article></div>";
        StringBuilder s=new StringBuilder(topo("Bíblia",true,acoes)+"<div class='pad'>"+leitor+
            "<div id='b-igreja' hidden><div class='capitulo'>"+
            botao("disabled","","Gênesis")+botao("disabled","","1")+"</div><article class='texto'>");
        for(int i=0;i<versiculos.length;i++) s.append("<p>").append(i+1).append(". ").append(versiculos[i]).append("</p>");
        return s.append("</article></div></div>").toString();
    }
    static String pesquisa() {
        return "<header class='barra'>"+acao("volta","Voltar","data-voltar")+
            "<input type='search' placeholder='Pesquise aqui' autocomplete='off' aria-label='Pesquise aqui'></header>"+
            vazio("baixar","Ainda não foi realizada nenhuma busca.")+"<div class='pad resultados' hidden></div>"+
            botao("aria-label='Filtrar' disabled","flutuante",icone("filtro"));
    }
}
