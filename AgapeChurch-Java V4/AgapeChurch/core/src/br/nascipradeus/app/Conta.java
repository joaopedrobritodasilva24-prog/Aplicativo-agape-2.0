package br.nascipradeus.app;

final class Conta extends Vista {
    static final String EXIBICAO = "<span data-nome></span>";
    private static String grupo(String nome,String ic,int percentual,String... campos) {
        String estado=percentual==0?"Não preenchido":percentual+"% Completo";
        String botao=percentual==0?"Começar":percentual==100?"Editar":"Continuar";
        StringBuilder s=new StringBuilder("<article class='cartao grupo'><details><summary>"+icone(ic)+
            "<div class='progresso'><h2>"+nome+"</h2><small>"+estado+"</small>"+progresso(percentual)
            +"</div>"+icone("descer")+"</summary><div class='campos'>");
        for (String campo:campos) {
            String valor=campo.equals("Igreja local")?"Ágape Church":"-";
            if(campo.equals("Nome completo")) valor=EXIBICAO;
            if(campo.equals("E-mail")) valor="<span data-email></span>";
            s.append(coluna(campo,valor));
        }
        return s.append("</div></details>").append(grande(botao)).append("</article>").toString();
    }
    static String perfil() {
        return topo("Meu perfil")+"<div class='pad'><h1>Você pode ajudar a igreja te conhecer preenchendo melhor o seu perfil.</h1>"
            +grupo("Dados básicos","dados",40,"Nome completo","Sexo","Data de nascimento","Estado civil","Possui necessidades especiais")
            +grupo("Contato","telefone",100,"Endereço","E-mail","Celular","Telefone")
            +grupo("Igreja","igreja",100,"Igreja local","Relação com a igreja","Data de Entrada","Entrada por",
            "Igreja de onde veio","Já se batizou?","Batismo por","Data do batismo","Aceitou a Jesus?",
            "Data em que aceitou a Jesus","É Líder?","É pastor?")
            +grupo("Documentos","nuvem",0)
            +grupo("Dados adicionais","cheia",0,"Escolaridade","Profissão","Nacionalidade","Naturalidade")+"</div>";
    }
    static String configuracoes() {
        return topo("Configurações")+"<div class='pad'>"
            +botao("disabled","item",icone("email")+"Redefinir email<small data-email></small>")
            +botao("disabled","item",icone("dados")+"Política de privacidade")
            +botao("disabled","item",icone("info")+"Sobre o App")
            +botao("disabled","item perigo",icone("lixo")+"Excluir conta")
            +botao("data-sair","item perigo",icone("sair")+"Sair")+"</div>";
    }
    private static String campo(String nome, String valor) {
        return "<fieldset><legend>"+nome+"</legend>"+valor+"</fieldset>";
    }
    static String membro() {
        return "<div class='girar'>"+acao("x","Fechar","data-voltar")+"<div class='lateral'>"
             +acao("download","Baixar","disabled")+acao("compartilhar","Compartilhar","disabled")
             +"</div><div class='documento'><div class='linha'>"+marca()+
             "<div class='foto'>"+icone("camera")+"Sua Foto</div></div><div class='grade'>"
             +campo("Nome Completo",EXIBICAO)+campo("Matrícula","—")+campo("Grupo","Membro")+campo("D. de Nasc.","-")+"</div></div></div>";
    }
}
