package br.nascipradeus.app;

import java.util.LinkedHashMap;
import java.util.Map;

/** As duas plataformas usam o mesmo registro de telas e o mesmo catálogo local. */
public final class Aplicativo extends Vista {
    public static final String INICIAL = "home";
    private static final String[][] RODAPE = {
        {"palavras","triangulo","Palavras"}, {"agenda","calendario","Agenda"},
        {"home","casa","Home"}, {"contribua","coracao","Contribua"}, {"mais","menu","Mais"}
    };

    private static Map<String,String> telas() {
        Map<String,String> t=new LinkedHashMap<>();
        t.put("home",Principal.home());
        t.put("palavras",Principal.palavras());
        t.put("agenda",Principal.agenda());
        t.put("contribua",Principal.contribua());
        t.put("mais",Principal.mais());
        t.put("contribuicoes",topo("Minhas Contribuições")+abas("Única","Recorrente")
            +"<div class='painel' data-painel='0'>"+vazio("","Você ainda não realizou nenhuma<br>contribuição única.")+"</div>");
        t.put("perfil",Conta.perfil());
        t.put("notificacoes",Comunidade.notificacoes());
        t.put("testemunhos",Comunidade.testemunhos());
        t.put("administracao",topo("Administração",true,botao("data-sair","a-sair","Sair"))+"<div class='pad' id='a-painel'></div>");
        t.put("discipulado",Discipulado.tela());
        t.put("trilhas",Conteudo.trilhas());
        t.put("aula",Conteudo.aula());
        t.put("aovivo",Conteudo.aoVivo());
        t.put("biblia",Conteudo.biblia());
        t.put("leituras",topo("Leituras",true,busca("leituras")));
        t.put("assinaturas",topo("Assinaturas"));
        t.put("paginas",topo("Nossas páginas")+abas("Curso"));
        t.put("oracao",Comunidade.oracao());
        t.put("downloads",topo("Downloads",true,busca("downloads"))+
            vazio("baixar","Ainda não foi cadastrado nenhum material para download."));
        t.put("contato",Comunidade.contato());
        t.put("grupos",superior("Grupos")+abas("Participando","Disponíveis","Pendentes")+
            "<p class='semgrupo' data-painel='0'>No momento não há grupos aprovados.</p>");
        t.put("carteirinhas",topo("Minhas carteirinhas")+"<div class='pad'>"+linha("Membro","","membro")+"</div>");
        t.put("membro",Conta.membro());
        t.put("pagamentos",topo("Dados de Pagamentos")+vazio("","Você ainda não adicionou cartão. Adicione e facilite suas transações.")+
            botao("disabled","principal adicionar",icone("cartao")+" adicionar cartão"));
        t.put("notas",topo("Notas",true,busca("notas"))+vazio("","Não existem anotações no momento.")+
            botao("disabled aria-label='Adicionar nota'","flutuante",icone("mais")));
        t.put("configuracoes",Conta.configuracoes());
        t.put("pesquisa",Conteudo.pesquisa());
        return t;
    }

    public static String gerar(String entrada) {
        Map<String,String> telas=telas();
        if(!telas.containsKey(entrada)) entrada=INICIAL;
        StringBuilder s=new StringBuilder(850000);
        s.append("<!doctype html><html lang='pt-BR'><head><meta charset='utf-8'>")
         .append("<meta name='viewport' content='width=device-width,initial-scale=1,viewport-fit=cover'>")
         .append("<meta http-equiv='Content-Security-Policy' content=\"default-src 'none'; img-src 'self' data: blob: https:; font-src data:; style-src 'unsafe-inline'; connect-src 'self'; manifest-src 'self'; worker-src 'self'; media-src https:; frame-src https://www.youtube-nocookie.com; script-src 'unsafe-inline'; base-uri 'none'; form-action 'none'\">")
         .append("<title>Ágape Church</title>");
        Recursos.favicon(s);
        s.append("<style>");
        Recursos.estilos(s);
        s.append("</style></head><body>");
        Recursos.icones(s);
        s.append("<main data-acesso='local' data-inicio='").append(entrada).append("'>");
        s.append(Acesso.formulario());
        for(Map.Entry<String,String> tela : telas.entrySet()) {
            String nome=tela.getKey();
            boolean principal=false;
            for(String[] aba : RODAPE) if(nome.equals(aba[0])) principal=true;
            s.append("<section class='tela").append(principal?" raiz":"").append("' id='").append(nome).append("'")
             .append(" hidden").append(">").append(tela.getValue()).append("</section>");
        }
        s.append("<nav hidden aria-label='Navegação principal'>");
        for (String[] aba: RODAPE) s.append(botao("data-nav='"+aba[0]+"'","",icone(aba[1])+"<span>"+aba[2]+"</span>"));
        s.append("</nav></main><aside id='nova-versao' hidden aria-live='polite' aria-labelledby='titulo-atualizacao'>")
         .append("<b id='titulo-atualizacao'>Atualização disponível</b>")
         .append("<p>Uma nova versão do Ágape Church está pronta.</p><div class='linha'>")
         .append(botao("id='adiar-versao'","","Agora não"))
         .append(botao("id='aplicar-versao'","principal","Atualizar agora"))
         .append("</div></aside><div id='rede-estado' hidden role='status'></div><script>");
        Recursos.interacoes(s);
        return s.append("</script></body></html>").toString();
    }
}
