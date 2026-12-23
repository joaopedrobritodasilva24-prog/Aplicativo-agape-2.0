package br.nascipradeus.app;

final class Discipulado extends Vista {
    static String tela() {
        return topo("Discipulado")+"<div class='pad'>"
            +"<div id='d-pesquisar'><h1>Marcar discipulado</h1>"
            +"<label for='d-busca'>Com quem você quer marcar?</label>"
            +"<div class='linha d-busca cartao'>"+icone("lupa")
            +"<input id='d-busca' type='search' autocomplete='off' maxlength='100' placeholder='Buscar por nome' aria-controls='d-resultados'></div>"
            +"<p id='d-dica' role='status'>Digite pelo menos duas letras do nome.</p>"
            +"<div id='d-resultados'></div></div>"
            +"<form class='cartao' id='d-form' hidden novalidate>"
            +"<h1>Marcar discipulado</h1><div class='linha d-escolha'><span class='retrato'>"+icone("pessoa")+"</span>"
            +"<strong id='d-escolhido'></strong>"+botao("id='d-trocar'","","Trocar")+"</div>"
            +"<div class='d-horario'><label>Dia<input id='d-dia' type='date' required></label>"
            +"<label>Horário<input id='d-hora' type='time' step='60' required></label></div>"
            +"<p>Horário de Brasília</p><p role='alert' id='d-erro' hidden></p>"
            +"<button class='principal' type='submit'>Marcar discipulado</button></form>"
            +"<p role='status' class='cartao' id='d-sucesso' hidden></p>"
            +"<p role='alert' id='d-falha' hidden></p>"
            +"<div id='d-agendados' hidden><h2>Meus discipulados</h2><div id='d-lista'></div></div>"
            +"<template id='d-pessoa'>"+botao("","linha cartao d-pessoa","<span class='retrato'>"+icone("pessoa")+"</span><strong></strong>"+icone("dir"))+"</template>"
            +"<template id='d-reuniao'>"+botao("","cartao d-reuniao","<strong></strong><span></span><time></time>")+"</template>"
            +"<template id='d-item'>"+botao("","cartao aviso d-item","<strong></strong><div></div><time></time>")+"</template>"
            +"</div><div class='fundo' id='d-modal' hidden role='dialog' aria-modal='true' aria-labelledby='d-titulo'>"
            +"<article class='dialogo' tabindex='-1'>"+botao("data-fechar aria-label='Fechar'","acao d-fechar",icone("x"))
            +"<h1 id='d-titulo'></h1><div id='d-texto'></div><div class='linha d-quando'>"+icone("calendario")+"<strong></strong></div>"
            +"<div role='alert' id='d-mensagem' hidden></div><div class='d-decidir'>"
            +botao("data-resposta='recusado'","principal d-negativo","Recusar")+botao("data-resposta='aceito'","principal","Aceitar")
            +"</div>"+botao("data-fechar","principal d-ok","Ok")+"</article></div>";
    }
}
