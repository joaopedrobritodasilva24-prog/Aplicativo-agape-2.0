package br.nascipradeus.app;

final class Comunidade extends Vista {
    private static final String[] TEMAS={"Área Espiritual","Casamento","Família","Saúde","Trabalho","Vida Financeira","Vida Ministerial","Outros"};
    private static final String[][] RELATOS={
        {"Ana Paula","Depois de 6 meses desempregada, hoje recebi a notícia de aprovação para uma vaga que espero tem 1 ano, início dia 19 de janeiro. Sou muito grata a Deus, Ele ouviu...","115"},
        {"Ana Júlia","Oii! Tudo bem?? Meu nome é Ana Júlia, e esse ano vai fazer 3 anos que Cristo me encontrou, e hoje eu decidi contar meu testemun...","103"},
        {"Priscila","Graça e Paz aos Irmãos! Venho por meio desta mensagem expressar minha gratidão a Deus por tudo que vem fazendo na minha vida e da minha família. ...","61"}
    };
    private static final String[][] AVISOS={
        {"NOITE DE UNÇÃO","18/10/2026 - 12:00","Vem aí nossa Noite de Unção! 🔥<br><br>Toda última quarta-feira do mês, uma noite de fé, oração ...",
            "Vem aí nossa Noite de Unção! 🔥<br><br>Toda última quarta-feira do mês, uma noite de fé, oração e busca pela presença de Deus, sob a direção da nossa Pra. Andréa Messias.<br><br>📅 28 de outubro, às 19h30<br>📍 Ágape Church — Av. Monteiro Lobato, 1522, Macedo, Guarulhos.<br><br>Convide alguém e venha com expectativa!","chamadauncao"},
        {"Hoje tem Encontro na Ágape Church","18/10/2026 - 09:00","É dia de encontro ! 🙌<br>Cultos às 9h e às 18h30, na Ágape Church – Sede.<br>📍 Avenida Monteiro Lobato, nº 1522....",
            "É dia de encontro ! 🙌<br><br>Cultos às 9h e às 18h30, na Ágape Church – Sede.<br>📍 Avenida Monteiro Lobato, nº 1522.<br>Separe esse tempo e venha viver o que Deus preparou para você!",""},
        {"Mães Intercessoras","18/10/2026 - 08:00","Mães Intercessoras<br><br>Todos os domingos, às 08h da manhã, temos um encontro...","",""},
        {"HOMENS DE VALOR","17/10/2026 - 19:00","HOMENS NATURAIS. PODER SOBRENATURAL.<br><br>Dia 23 de outubro, às 20h, temos um encontro no Homens...","",""},
        {"CONFERÊNCIA MULHERES DE FUTURO ÁGAPE CHURCH SEDE","17/10/2026 - 18:00","VEM AÍ A CONFERÊNCIA MULHERES DE FUTURO 2026!<br>ÁGAPE CHURCH — SEDE<br>...","",""},
        {"PRÉ CONFERÊNCIA MULHERES DE FUTURO","17/10/2026 - 17:00","O ESQUENTA PARA A NOSSA CONFERÊNCIA VAI SER IMPERDÍVEL!","",""}
    };
    static String notificacoes() {
        StringBuilder lista=new StringBuilder(superior("Notificações",busca("notificacoes"),botao("data-ler-todos","","Ler todos"))
            +abas("Novas","Lidas")+"<div class='pad avisos'>");
        StringBuilder detalhes=new StringBuilder();
        for(int i=0;i<AVISOS.length;i++) {
            String[] a=AVISOS[i];
            String conteudo="<strong>"+a[0]+"</strong><div>"+a[2]+"</div><time>"+a[1]+"</time>";
            boolean completo=!a[3].isEmpty();
            lista.append(botao("data-aviso='"+i+"' data-termo='"+a[0]+"' "+(completo?"":"disabled"),"cartao aviso",conteudo));
            if (completo) {
                String foto=a[4].isEmpty()?"":arte(a[4],a[0]);
                detalhes.append("<div class='fundo' hidden role='dialog' aria-modal='true' aria-label='"+a[0]+"' id='aviso"+i+"'>"
                    +"<article class='dialogo'>"+foto+"<div class='recebido'>Recebido às 13:23 em 18/10/2026</div><h1>"+a[0]+"</h1>"
                    +"<div>"+a[3]+"</div>"+botao("data-fechar","principal","Ok")+"</article></div>");
            }
        }
        return lista.append("</div>").append(detalhes).toString();
    }
    static String relatos() {
        StringBuilder lista=new StringBuilder();
        for(int i=0;i<RELATOS.length;i++) {
            String[] r=RELATOS[i];
            lista.append("<article class='cartao relato' data-tema='Outros'><div class='linha autor'><span class='retrato'>")
              .append(icone("pessoa")).append("</span>").append(r[0]).append("</div><span class='assunto'>Outros</span><p>")
              .append(r[1]).append(" &nbsp;").append(botao("disabled","","Ver mais")).append("</p><div class='linha celebrar'>")
              .append(botao("data-celebrar='"+i+"' aria-pressed='false' aria-label='Celebrar'","fav",icone("coracao")))
              .append("<span class='mini'>").append(icone("quadro")).append("</span><span><b data-conta='"+i+"' data-base='"+r[2]+"'>")
              .append(r[2]).append("</b> pessoas celebraram</span></div></article>");
        }
        return lista.toString();
    }
    static String testemunhos() {
        StringBuilder s=new StringBuilder(superior("Testemunhos")+"<div class='carrossel temas'>");
        for(String t:TEMAS) s.append(botao("data-filtrar='"+t+"' aria-pressed='false'","",t));
        return s.append("</div><div class='pad'>").append(relatos()).append("</div>")
            .append(botao("disabled","flutuante",icone("mais")+"Testemunhar")).toString();
    }
    static String oracao() {
        return topo("Pedido de oração")+"<div class='pad formulario'><h2>Faça um pedido de oração para que a igreja interceda por você.</h2>"
            +"<select aria-label='Selecione uma área' disabled><option>Selecione uma área</option></select>"
            +"<textarea placeholder='Preencha o motivo de oração' aria-label='Preencha o motivo de oração'></textarea>"
            +"<label><input type='checkbox'> Permitir contato via Whatsapp</label>"+grande("Enviar")+"</div>";
    }
    static String contato() {
        return topo("Fale Conosco")+"<div class='pad formulario'><p>Envie uma mensagem para a igreja.</p>"
            +"<input type='text' aria-label='Assunto' placeholder='Assunto' autocomplete='off'>"
            +"<textarea aria-label='Mensagem' placeholder='Mensagem'></textarea>"+grande("Enviar")+"</div>";
    }
}
