// A prévia funciona localmente. O servidor ativa o modo compartilhado na própria página.
const Acesso = (function () {
    'use strict';
    const remoto = document.querySelector('main').dataset.acesso==='servidor';
    let temporaria='', gravacoes=0;
    const prefixo = 'agape.v1.', chaveSessao = prefixo+'sessao';
    const invalido = 'E-mail ou senha incorretos.';
    const duplicado = 'Este e-mail já está cadastrado. Use a opção Entrar.';
    const indisponivel = 'Abra o arquivo em um navegador com armazenamento local habilitado.';
    const rede = 'Não foi possível conectar ao servidor. Tente novamente.';
    class Aviso extends Error {}
    const b64 = bytes => btoa(String.fromCharCode(...new Uint8Array(bytes)));
    const aleatorio = n => b64(crypto.getRandomValues(new Uint8Array(n)));
    const codificar = s => new TextEncoder().encode(s);
    const resumo = async s => b64(await crypto.subtle.digest('SHA-256',codificar(s)));
    async function verificar(senha,sal) {
        const chave = await crypto.subtle.importKey('raw',codificar(senha),'PBKDF2',false,['deriveBits']);
        return b64(await crypto.subtle.deriveBits({name:'PBKDF2',salt:codificar(sal),
            iterations:600000,hash:'SHA-256'},chave,256));
    }
    async function local(acao,dados) {
        if (acao==='sair') {
            const sessao=JSON.parse(localStorage.getItem(chaveSessao));
            if(sessao && (sessao.chave.startsWith(prefixo+'conta.') || sessao.chave===prefixo+'gestor')) {
                const conta=JSON.parse(localStorage.getItem(sessao.chave));
                if(conta && conta.sessao===await resumo(sessao.token)) {
                    conta.sessao=null;
                    conta.ate=0;
                    localStorage.setItem(sessao.chave,JSON.stringify(conta));
                }
            }
            localStorage.removeItem(chaveSessao);
            return null;
        }
        if (acao==='sessao') {
            const sessao=JSON.parse(localStorage.getItem(chaveSessao));
            if(!sessao) return null;
            const conta=JSON.parse(localStorage.getItem(sessao.chave));
            if(conta && conta.ate>Date.now() && conta.sessao===await resumo(sessao.token))
                return {nome:conta.nome,email:conta.email,id:sessao.chave,admin:sessao.chave===prefixo+'gestor',controle:conta.controle};
            localStorage.removeItem(chaveSessao);
            return null;
        }
        const admin=dados.email==='adm' && acao==='entrar';
        const chave=admin?prefixo+'gestor':prefixo+'conta.'+await resumo(dados.email);
        let conta=JSON.parse(localStorage.getItem(chave));
        if(admin && !conta && dados.senha==='adm') {
            const sal=aleatorio(16);
            conta={nome:'Administrador',email:'adm',sal,verificador:await verificar(dados.senha,sal)};
        } else if(acao==='cadastrar') {
            if(conta) throw new Aviso(duplicado);
            const sal=aleatorio(16);
            conta={nome:dados.nome,email:dados.email,sal,controle:aleatorio(16),verificador:await verificar(dados.senha,sal)};
            if(localStorage.getItem(chave)) throw new Aviso(duplicado);
        } else {
            const teste=await verificar(dados.senha,conta?conta.sal:aleatorio(16));
            if(!conta || teste!==conta.verificador) throw new Aviso(invalido);
        }
        const token=dados.lembrar?aleatorio(32):null;
        conta.sessao=token?await resumo(token):null;
        conta.ate=token?Date.now()+30*86400000:0;
        localStorage.removeItem(chaveSessao);
        localStorage.setItem(chave,JSON.stringify(conta));
        if(token) localStorage.setItem(chaveSessao,JSON.stringify({chave,token}));
        return {nome:conta.nome,email:conta.email,id:chave,admin,controle:conta.controle};
    }
    async function servidor(acao,dados,identidade) {
        const escrita=!['sessao','painel/esperar','painel/dados','discipulado/listar','discipulado/buscar','biblia'].includes(acao);
        if(escrita) gravacoes++;
        const controle = new AbortController();
        const prazo = setTimeout(()=>controle.abort(),15000);
        try {
            const headers={'X-Agape':'1'};
            if(temporaria) headers['X-Agape-Sessao']=temporaria;
            if(identidade) headers['X-Agape-Conta']=identidade;
            const r=await fetch('/conta/'+acao,{method:'POST',mode:'same-origin',credentials:'same-origin',
                headers,body:new URLSearchParams(dados),signal:controle.signal});
            if(typeof Atualizacao!=='undefined') Atualizacao.verificar(r.headers.get('X-Agape-Versao'));
            if(identidade) {
                if(r.status===401) throw Object.assign(new Aviso('Sessão encerrada. Entre novamente.'),{expirou:true});
                if(r.status===429) throw new Aviso('Aguarde um momento e tente novamente.');
                if(!r.ok) {
                    const resposta=await r.json().catch(()=>({}));
                    throw new Aviso(resposta.erro || rede);
                }
                return r.json();
            }
            if(r.ok) temporaria=r.headers.get('X-Agape-Sessao')||'';
            if(r.status===204) return null;
            if(r.status===409) throw new Aviso(duplicado);
            if(r.status===401) throw new Aviso(invalido);
            if(r.status===429) throw new Aviso('Muitas tentativas. Aguarde um minuto.');
            if(!r.ok) throw new Aviso(rede);
            const conta=await r.json();
            if(!conta.nome || !conta.email) throw new Aviso(rede);
            return conta;
        } finally {clearTimeout(prazo);if(escrita) gravacoes--;}
    }
    async function executar(acao,dados={}) {
        try { return await (remoto?servidor:local)(acao,dados); }
        catch(e) { throw e instanceof Aviso ? e : new Aviso(remoto?rede:indisponivel); }
    }

    function preparar(entrar) {
        const id=n=>document.getElementById(n);
        const form=id('identificacao'), nome=id('nome-conta'), email=id('email-conta'), senha=id('senha-conta');
        const troca=id('alternar-conta'), lembrar=id('lembrar'), ver=id('revelar');
        const enviar=form.querySelector('[type=submit]'), aviso=id('aviso-acesso');
        let cadastro=false, ocupado=false;
        function erro(texto,campo) {
            aviso.textContent=texto;
            aviso.hidden=!texto;
            if(campo) campo.focus();
        }
        function bloquear(estado) {
            ocupado=estado;
            for(const c of form.elements) c.disabled=estado || (c===nome && !cadastro);
            form.setAttribute('aria-busy',String(estado));
            enviar.textContent=estado?'Aguarde…':cadastro?'Criar conta':'Entrar';
        }
        function revelar(visivel) {
            senha.type=visivel?'text':'password';
            ver.setAttribute('aria-pressed',String(visivel));
            ver.setAttribute('aria-label',visivel?'Ocultar senha':'Mostrar senha');
        }
        function modo(registro) {
            cadastro=registro;
            erro('');
            nome.required=cadastro;
            email.type=cadastro?'email':'text';
            id('login-rotulo').textContent=cadastro?'E-mail':'E-mail ou login';
            id('rotulo-nome').hidden=!cadastro;
            senha.value='';
            senha.autocomplete=cadastro?'new-password':'current-password';
            senha.placeholder=cadastro?'Mínimo de 8 caracteres':'';
            revelar(false);
            id('acao-conta').textContent=cadastro?'Criar conta':'Entrar';
            troca.previousElementSibling.textContent=cadastro?'Já tem conta?':'Ainda não tem conta?';
            troca.textContent=cadastro?'Entrar':'Criar conta';
            bloquear(false);
        }
        ver.onclick=()=>revelar(senha.type==='password');
        troca.onclick=()=>modo(!cadastro);
        form.oninput=()=>erro('');
        form.onsubmit=async function(e) {
            e.preventDefault();
            if(ocupado) return;
            const dados={nome:nome.value.trim(),email:email.value.trim().toLowerCase(),
                         senha:senha.value,lembrar:lembrar.checked};
            if(cadastro && !dados.nome) return erro('Informe seu nome completo.',nome);
            const adm=!cadastro && dados.email==='adm';
            if(!adm && (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(dados.email) || !email.validity.valid))
                return erro('Informe um e-mail válido.',email);
            if((!adm && dados.senha.length<8) || !dados.senha.length || dados.senha.length>128)
                return erro('A senha deve ter de 8 a 128 caracteres.',senha);
            erro('');
            bloquear(true);
            try {
                const conta=await executar(cadastro?'cadastrar':'entrar',dados);
                form.reset();
                modo(false);
                entrar(conta);
            } catch(e) {erro(e.message);}
            finally {bloquear(false);}
        };
        return {
            voltar() {
                if(ocupado) return true;
                if(!cadastro) return false;
                modo(false);
                return true;
            },
            async iniciar(restaurar) {
                form.reset();
                modo(false);
                if(!restaurar) return;
                bloquear(true);
                try {
                    const conta=await executar('sessao');
                    if(conta) entrar(conta);
                } catch(e) {erro(e.message);}
                finally {bloquear(false);}
            }
        };
    }
    async function discipulado(identidade,acao,dados) {
        if(!remoto || !identidade) throw new Aviso('Entre novamente para acessar o discipulado.');
        try {return await servidor('discipulado/'+acao,dados,identidade);}
        catch(e) {throw e instanceof Aviso?e:new Aviso(rede);}
    }
    async function pessoaLocal(acao,d) {
        const k=prefixo+'conta.', m=prefixo+'discipulado.';
        const inicio=acao==='adicionar';
        const antiga=inicio?null:JSON.parse(localStorage.getItem(d.id));
        if(!inicio && (!d.id.startsWith(k)||!antiga)) throw new Error('Cadastro indisponível.');
        const id=k+await resumo(d.email);
        if(acao!=='remover' && (inicio || id!==d.id) && localStorage.getItem(id)) throw new Error(duplicado);
        if(acao!=='remover') {
            const conta=antiga || {sal:aleatorio(16)};
            conta.nome=d.nome;conta.email=d.email;
            if(d.senha) conta.verificador=await verificar(d.senha,conta.sal);
            if(inicio||d.senha||id!==d.id) {
                conta.sessao=null;conta.ate=0;conta.controle=aleatorio(16);
            }
            localStorage.setItem(id,JSON.stringify(conta));
        }
        if(!inicio && (acao==='remover'||id!==d.id)) {
            for(const chave of Object.keys(localStorage).filter(k=>k.startsWith(m)||k.startsWith(prefixo+'inbox.'))) {
                const r=JSON.parse(localStorage.getItem(chave));
                if([r.de,r.para].includes(d.id)) {
                    if(acao==='remover') localStorage.removeItem(chave);
                    else {
                        if(r.de===d.id) r.de=id;
                        if(r.para===d.id) r.para=id;
                        localStorage.setItem(chave,JSON.stringify(r));
                    }
                }
            }
            localStorage.removeItem(d.id);
        }
    }
    return {preparar,remoto,discipulado,pessoaLocal,gravando:()=>gravacoes>0,temporaria:()=>!!temporaria,
        biblia:(id,dados)=>servidor('biblia',dados,id),
        painel:(id,acao,dados)=>servidor('painel/'+acao,dados,id),sair:()=>executar('sair')};
})();
