package br.nascipradeus.app;

final class Principal extends Vista {
    private static final String[][] VIDEOS={
        {"renovando","Renovando as forças","Samuel Figueiredo","Assista completo !"},
        {"casa","Uma fé ensinada dentro de casa","Alex e Vitória","Assista na íntegra"},
        {"geracao","Família e igreja formando uma geração","Vanderson e Benício","Assista na íntegra"},
        {"poder","Poder para mudar","","Mensagem ministrada ..."},
        {"recomece","Recomece","","Nosso Pastor recebeu ..."}
    };
    private static final String[][] DESTAQUES={
        {"testemunho","Compartilhe seu testemunho"},{"salve","Salve-se ! do que fizeram com você"},
        {"proteja","Proteja Sua Mente"},{"quilo","SOCIAL ÁGAPE CHURCH"}
    };
    private static final String[][] EVENTOS={
        {"conexao","Ministério conexão","16/01 (Sex), 21:40","sim"},
        {"ndn","NDN 18 a 40 anos (Fundamentação Bíblica)","17/01 (Sáb), 17:30","sim"},
        {"ndnquarenta","NDN 40+(Fundamentação Bíblica&nbsp;)","18/01 (Dom), 08:00","sim"},
        {"homens","HOMENS DE VALOR","23/10 (Sex), 20:00",""},
        {"uncao","NOITE DE UNÇÃO","28/10 (Qua), 19:30",""},
        {"consolai","CONSOLAI","31/10 (Sáb), 19:30",""},
        {"batismo","Batismo","01/11 (Dom), 17:00","sim"},
        {"pre","PRÉ CONFERÊNCIA MULHERES DE FUTURO","06/11 (Sex), 19:45",""},
        {"conferencia","CONFERÊNCIA MULHERES DE FUTURO","",""}
    };

    private static String miniatura(String[] m, boolean autor) {
        String foto=arte(m[0],m[1]);
        if(!autor && (m[0].equals("casa") || m[0].equals("geracao") || m[0].equals("renovando"))) {
            foto="<div class='play'>"+foto+icone("triangulo")+"</div>";
        }
        return "<article class='video' data-termo='"+m[1]+"'>"+foto+
            "<div class='nome'>"+m[1]+"</div><div class='sub'>"+m[autor?2:3]+"</div></article>";
    }
    static String home() {
        String cab="<div class='painel-home'><div class='marca'>"+marca()+"</div>"
           +"<div class='saudacao linha'>"+botao(destino("perfil"),"avatar",icone("pessoa")+"<i>"+icone("lapis")+"</i>")
           +botao(destino("perfil"),"usuario","Bom te ver de novo,<strong>"+Conta.EXIBICAO+" 👋</strong>")
           +botao(destino("notificacoes")+" aria-label='Notificações'","sino",icone("sino")+"<i></i>")+"</div>"
           +botao("disabled","humor linha","<span>😀</span> Como está se sentindo hoje?"+icone("dir"))+"</div>";
        String agenda=botao(destino("agenda"),"chamada",icone("evento")
           +"<span>Existem eventos acontecendo neste momento.<br><b>Você pode clicar aqui para ver os eventos e se inscrever para participar.</b></span>");
        String paraVoce=miniatura(VIDEOS[0],true)+"<div class='dupla'>"+miniatura(VIDEOS[1],true)+miniatura(VIDEOS[2],true)
           +"</div>"+botao(destino("palavras"),"ver","Ver todos")+"<hr><h2>Testemunhos</h2>"+Comunidade.relatos()
           +botao(destino("testemunhos"),"ver","VER TODOS");
        StringBuilder noticias=new StringBuilder("<div class='dupla'>");
        for(String[] d:DESTAQUES) noticias.append("<article>").append(arte(d[0],d[1])).append("<div class='nome'>").append(d[1]).append("</div></article>");
        noticias.append("</div>").append(botao("disabled","ver","VER TODOS"));
        return cab+"<div class='pad'>"+secao("Minha Agenda",false,agenda)+secao("Para sua edificação",true,paraVoce)
            +secao("Fique por dentro",true,noticias.toString())+"</div>";
    }
    private static String faixa(String titulo, String classe, int... ids) {
        StringBuilder s=new StringBuilder("<div class='faixa "+classe+"'><h2>"+titulo+"</h2><div class='carrossel'>");
        for(int id:ids) s.append(miniatura(VIDEOS[id],false));
        return s.append("</div></div>").toString();
    }
    static String palavras() {
        return topo("Palavras",false,busca("palavras"))+faixa("Em destaque","destaque",0,1,2)
            +"<div class='todos'><span>Todos</span></div>"+faixa("Porque você está em","",0,1,2)+faixa("Mais populares","",3,4)
            +faixa("Adicionados recentemente","",0,1,2);
    }

    static String agenda() {
        StringBuilder s=new StringBuilder("<div class='cab-agenda'><div class='linha'>"+busca("agenda")+
            acao("pasta","Pasta","disabled")+"</div><h1>Agenda</h1></div><div class='pad'>");
        s.append(arte("teologia","Curso livre de Teologia")).append("<div class='pontos' aria-hidden='true'>");
        for(int i=0; i<6; i++) s.append(i==2?"<i class='atual'></i>":"<i></i>");
        s.append("</div><div class='linha proximos'>Próximos").append(botao("disabled","filtro","Filtrar"+icone("baixo"))).append("</div>");
        for(String[] ev:EVENTOS) {
            String tag=ev[3].isEmpty()?"":"<span class='tag'>Inscrições abertas</span>";
            s.append("<article class='evento cartao' data-termo='").append(ev[1]).append("'>").append(arte(ev[0],ev[1]))
             .append("<div class='info'><div class='linha'><span>").append(ev[1]).append("</span>")
             .append(botao("data-favorito='"+ev[0]+"' aria-label='Favorito' aria-pressed='false'","fav",icone("coracao")))
             .append("</div><div class='linha data'>").append(tag).append("<time>").append(ev[2]).append("</time></div></div></article>");
        }
        return s.append("</div>").toString();
    }
    private static String campanha(String foto, String nome) {
        return "<article class='projeto' data-termo='"+nome+"'><div class='capa'>"+arte(foto,nome)
            +botao("disabled aria-label='Compartilhar'","compartilhar",icone("compartilhar"))+"</div><div class='nome'>"+nome+"</div>"
            +botao("disabled","principal",icone("coracao")+"Colabore")+"</article>";
    }
    static String contribua() {
        return topo("Contribua",false,busca("contribua")+acao("recibo","Minhas Contribuições",destino("contribuicoes")))
           +"<div class='pad'><h2>Projetos e ações</h2><div class='dupla'>"+campanha("dizimos","Dízimos | Oferta")
           +campanha("parking","Ágape Parking - Pavimentação do Est...")+"</div></div>";
    }
    static String mais() {
        return topo("Menu mais",false,"")+"<div class='pad'><div class='minha-conta'>"
           +botao(destino("perfil"),"linha resumo",icone("perfil")+"<div><strong>"+Conta.EXIBICAO+
           "</strong><small>45% Completo</small>"+progresso(45)+"</div>")
           +linha("Ver meu perfil","perfil","perfil")+"</div>"
           +botao("hidden id='a-menu' data-go='administracao'","linha item",icone("dados")+"<span>Administração</span>"+icone("seta"))
           +linha("Trilhas","mapa","trilhas")+linha("Discipulado","calendario","discipulado")
           +linha("Ao vivo","ao","aovivo")+linha("Bíblia","biblia","biblia")
           +linha("Leituras","livro","leituras")+linha("Nossas páginas","globo","paginas")
           +linha("Pedido de oração","orar","oracao")+linha("Testemunhos","maos","testemunhos")
           +botao("disabled id='a-assinaturas'","linha item",icone("estrela")+"<span>Assinaturas</span>"+icone("seta"))+linha("Downloads","download","downloads")
           +linha("Compartilhar","compartilhar","")+linha("Contato","mensagem","contato")
           +botao("data-sair","linha item",icone("sair")+"<span>Sair</span>"+icone("seta"))+"</div>";
    }
}
