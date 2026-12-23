package br.nascipradeus.app;

/** A mesma tela alterna entre entrada e cadastro. */
final class Acesso extends Vista {
    static String formulario() {
        return "<section class='tela' id='acesso' aria-labelledby='acao-conta'><div class='entrada-conta'>"
            +marca()+"<form id='identificacao' class='cartao' novalidate>"
            +"<h1 id='acao-conta'>Entrar</h1>"
            +"<label class='campo-acesso' id='rotulo-nome' hidden>Nome completo"
            +"<input id='nome-conta' name='nome' autocomplete='name' maxlength='100' autocapitalize='words' disabled></label>"
            +"<label class='campo-acesso'><span id='login-rotulo'>E-mail ou login</span>"
            +"<input id='email-conta' name='email' type='text' autocomplete='username' inputmode='email' autocapitalize='none' spellcheck='false' maxlength='254' required></label>"
            +"<div class='campo-acesso'><label for='senha-conta'>Senha</label><div class='linha senha'>"
            +"<input id='senha-conta' name='senha' type='password' minlength='8' maxlength='128' autocomplete='current-password' required>"
            +botao("id='revelar' aria-label='Mostrar senha' aria-pressed='false'","acao",
                "<svg class='ico' viewBox='0 0 24 24' aria-hidden='true'><path d='M2 12q10-15 20 0-10 15-20 0Z'/><circle cx='12' cy='12' r='3.1'/><path class='risco' d='M4 4l16 16'/></svg>")
            +"</div></div>"
            +"<label class='linha lembrar'><input type='checkbox' id='lembrar' name='lembrar'>Manter conectado</label>"
            +"<p role='alert' id='aviso-acesso' hidden></p><button type='submit' class='principal'>Entrar</button>"
            +"<div class='troca-conta'><span>Ainda não tem conta?</span> "
            +botao("id='alternar-conta'","","Criar conta")+"</div></form></div></section>";
    }
}
