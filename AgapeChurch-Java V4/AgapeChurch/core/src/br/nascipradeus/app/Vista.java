package br.nascipradeus.app;

/** Componentes de apresentação. Os textos vêm exclusivamente dos arquivos do aplicativo. */
abstract class Vista {
    static String icone(String id) {
        return "<svg class='ico i-"+id+"' viewBox='0 0 24 24' aria-hidden='true'><use href='#i-"+id+"' xlink:href='#i-"+id+"'/></svg>";
    }
    static String arte(String id, String alt) {
        return "<div class='arte im-"+id+"' role='img' aria-label='"+alt+"'>"+Marca.sobre(id)+"</div>";
    }
    static String marca() {
        return "<div class='assinatura'><div class='arte im-logo' aria-hidden='true'></div><b>Ágape Church</b></div>";
    }
    static String destino(String id) {
        return id.isEmpty() ? "disabled" : "data-go='"+id+"'";
    }
    static String botao(String atributos, String css, String conteudo) {
        return "<button type='button' class='"+css+"' "+atributos+">"+conteudo+"</button>";
    }
    static String acao(String icone, String nome, String acao) {
        return botao("aria-label='"+nome+"' "+acao, "acao", icone(icone));
    }
    static String busca(String origem) {
        return acao("lupa","Pesquisar","data-busca='"+origem+"'");
    }
    static String topo(String titulo, boolean voltar, String direita) {
        return "<header class='barra'>"+(voltar?acao("volta","Voltar","data-voltar"):"")
            +"<span>"+titulo+"</span><div class='dir'>"+direita+"</div></header>";
    }
    static String topo(String titulo) {return topo(titulo,true,"");}
    static String superior(String titulo, String botoes, String lateral) {
        return "<div class='cab'><div class='linha'>"+acao("esq","Voltar","data-voltar")
             +"<div class='dir'>"+botoes+"</div></div><div class='linha rotulo'><h1>"+titulo+"</h1>"+lateral+"</div></div>";
    }
    static String superior(String titulo) {return superior(titulo,"","");}
    static String vazio(String ic, String texto) {
        return "<div class='vazio'>"+(ic.isEmpty()?"":icone(ic))+"<div>"+texto+"</div></div>";
    }
    static String abas(String... opcoes) {
        StringBuilder html = new StringBuilder("<div class='abas' role='tablist'>");
        for(int i=0; i<opcoes.length; i++) {
            html.append(botao("role='tab' data-aba='"+i+"' aria-selected='"+(i==0)+"'","",""+opcoes[i]));
        }
        return html.append("</div>").toString();
    }
    static String progresso(int valor) {
        return "<div class='trilho' role='progressbar' aria-valuenow='"+valor+"' aria-valuemin='0' aria-valuemax='100'><div style='width:"+valor+"%'></div></div>";
    }
    static String linha(String titulo, String ic, String pagina) {
        return botao(destino(pagina),"linha item", (ic.isEmpty()?"":icone(ic))+"<span>"+titulo+"</span>"+icone("seta"));
    }
    static String grande(String texto) {return botao("disabled","principal",texto);}
    static String secao(String titulo, boolean aberta, String conteudo) {
        return "<details class='cartao bloco' "+(aberta?"open":"")+"><summary class='linha'><h2>"+titulo+
            "</h2><span class='estado'></span>"+icone("baixo")+"</summary><div class='miolo'>"+conteudo+"</div></details>";
    }
    static String pequenaImagem() {return "<div class='semimg'>"+icone("quadro")+"</div>";}
    static String coluna(String titulo, String conteudo) {
        return "<div class='coluna'><strong>"+titulo+"</strong><span>"+conteudo+"</span></div>";
    }
}
