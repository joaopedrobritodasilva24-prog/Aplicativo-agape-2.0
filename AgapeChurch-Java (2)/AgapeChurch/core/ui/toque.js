(function iniciar(restaurar) {
    'use strict';
    const um = (q, no) => (no || document).querySelector(q);
    const todos = (q, no) => Array.from((no || document).querySelectorAll(q));
    const porId = id => document.getElementById(id);
    const app = um('main'), nav = um('nav');
    const limpa = app.cloneNode(true);
    let conectado=false, encontros=null, painel=null, biblia=null;
    const telas = todos('section.tela', app);
    const notificacoes = porId('notificacoes');
    const pesquisa = porId('pesquisa');
    const entrada = um('input',pesquisa);
    const lidos = new Set();
    let atual, origem = 'palavras', historico = [], modal = null;
    const eTela = id => telas.some(t => t.id === id);

    // Os elementos fixos ficam fora da região de rolagem de cada página.
    const fixos = [];
    telas.forEach(tela => {
        tela.hidden=true;
        todos('.flutuante, .adicionar', tela).forEach(botao => {
            botao.dataset.fixo = tela.id;
            botao.hidden=true;
            app.appendChild(botao);
            fixos.push(botao);
        });
    });
    function fechar() {
        if (!modal) return false;
        modal.hidden=true;
        if(modal.classList.contains('a-modal')) modal.remove();
        modal=null;
        if (atual) atual.style.overflowY='';
        return true;
    }
    function mostrar(id, guardar) {
        if (!eTela(id) || (!conectado && id!=='acesso')) return;
        if(id==='administracao' && (!painel||!painel.admin)) id='home';
        if (atual && atual.id==='aula' && id!=='aula') pararVideo();
        fechar();
        const nova=porId(id);
        if (atual === nova) {
            atual.scrollTop=0;
            return;
        }
        if (atual && guardar) historico.push(atual.id);
        if (atual) atual.hidden=true;
        atual=nova;
        atual.hidden=false;
        nav.hidden=!atual.classList.contains('raiz');
        fixos.forEach(b => b.hidden = b.dataset.fixo!==id);
        todos('[data-nav]').forEach(b => {
            if (b.dataset.nav===id) b.setAttribute('aria-current','page');
            else b.removeAttribute('aria-current');
        });
        if (id==='pesquisa') entrada.focus();
        if (encontros) encontros.abrirTela(id);
        if (painel) painel.abrir(id);
        if (biblia) biblia.tela(id);
    }
    function voltar() {
        if (!conectado) return acesso.voltar();
        if (fechar()) return true;
        if (atual.id==='administracao'&&painel.voltar()) return true;
        if (!historico.length && atual.id==='home') return false;
        mostrar(historico.pop() || 'home', false);
        return true;
    }
    window.voltar = voltar;
    function selecionarAba(tela, indice) {
        todos('[data-aba]',tela).forEach(b => b.setAttribute('aria-selected',String(b.dataset.aba===indice)));
        todos('[data-painel]',tela).forEach(p => p.hidden=p.dataset.painel!==indice);
        if (tela===notificacoes) atualizarAvisos();
    }
    function atualizarAvisos() {
        const lidas=um('[data-aba="1"]',notificacoes).getAttribute('aria-selected')==='true';
        const lista=todos('[data-aviso]',notificacoes);
        lista.forEach(b => b.hidden=lidos.has(b.dataset.aviso)!==lidas);
        const novos=encontros?encontros.filtrar(lidas):0;
        const sino=um('.sino i');
        sino.hidden=!novos && lista.every(b => lidos.has(b.dataset.aviso));
        sino.classList.toggle('d-numero',!!novos);
        sino.textContent=novos?(novos>99?'99+':String(novos)):'';
        um('.sino').setAttribute('aria-label',novos?'Notificações de discipulado, '+novos+' novas':'Notificações');
    }
    function atividades(escolhas,totais) {
        const marcas=new Set(escolhas);
        if(biblia) biblia.receber(escolhas.find(k=>k.startsWith('b.')));
        lidos.clear();
        escolhas.filter(k=>k.startsWith('l.')).forEach(k=>lidos.add(k.slice(2)));
        todos('[data-favorito]').forEach(b=>pressionar(b,marcas.has('f.'+b.dataset.favorito)));
        todos('[data-celebrar]').forEach(b=>pressionar(b,marcas.has('c.'+b.dataset.celebrar)));
        todos('[data-conta]').forEach(n=>n.textContent=Number(n.dataset.base)+Number(totais[n.dataset.conta]||0));
        atualizarAvisos();
    }
    function ler(id) {
        if(!lidos.has(id)) painel.escolher('l',[id],true);
        lidos.add(id);
        atualizarAvisos();
    }
    function abrirAviso(id) {
        const detalhe=porId('aviso'+id);
        if (!detalhe) return;
        ler(id);
        exibirDialogo(detalhe);
    }
    function exibirDialogo(detalhe) {
        fechar();
        modal=detalhe;
        atual.appendChild(modal);
        atual.style.overflowY='hidden';
        modal.hidden=false;
        modal.scrollTop=0;
        const aviso=um('.dialogo',modal);
        aviso.tabIndex=-1;
        aviso.focus({preventScroll:true});
    }
    function normalizar(t) {
        return t.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g,'').trim();
    }
    function buscar() {
        const termo=normalizar(entrada.value);
        const saida=um('.resultados',pesquisa);
        um('.vazio',pesquisa).hidden=!!termo;
        saida.hidden=!termo;
        saida.textContent='';
        pesquisa.scrollTop=0;
        if (!termo) return;
        const vistos=new Set();
        todos('[data-termo]',porId(origem)).forEach(c => {
            const nome=c.dataset.termo;
            if (!vistos.has(nome) && normalizar(nome+' '+c.textContent).includes(termo)) {
                vistos.add(nome);
                const copia=c.cloneNode(true);
                copia.hidden=false;
                saida.appendChild(copia);
            }
        });
    }
    function pressionar(b, estado) { b.setAttribute('aria-pressed',String(estado)); }
    function alternar(b) {
        const ativo=b.getAttribute('aria-pressed')!=='true';
        pressionar(b,ativo);
        return ativo;
    }
    function selecionarInicial() {
        if (!conectado) return;
        historico=[];
        const hash=location.hash.substring(1);
        const alvo=eTela(hash)?hash:(painel&&painel.admin?'administracao':app.dataset.inicio);
        mostrar(alvo==='aula'?'trilhas':alvo==='acesso'?'home':alvo,false);
    }
    const player=porId('reprodutor');
    function pararVideo() {
        const video=um('video',player);
        if(video) {
            video.onerror=null;
            video.pause();
            video.removeAttribute('src');
            video.load();
        }
        player.textContent='';
        player.hidden=true;
    }
    function abrirCurso(b) {
        pararVideo();
        const aviso=um('#aula .vazio');
        aviso.hidden=false;
        porId('titulo-curso').textContent=b.dataset.curso;
        mostrar('aula',true);
        let url;
        try {url=new URL(b.dataset.video);} catch(e) {return;}
        if(url.protocol!=='https:' || url.username || url.password) return;
        const host=url.hostname.replace(/^(www\.|m\.)/,'');
        const yt=['youtube.com','youtube-nocookie.com','youtu.be'].includes(host);
        if(yt) {
            const partes=url.pathname.split('/');
            const id=host==='youtu.be'?partes[1]:partes[1]==='watch'?url.searchParams.get('v'):partes[2];
            if(!/^[\w-]{11}$/.test(id||'')) return;
            const frame=document.createElement('iframe');
            frame.title=b.dataset.curso;
            frame.allow='autoplay; fullscreen; encrypted-media; picture-in-picture';
            frame.allowFullscreen=true;
            frame.referrerPolicy='strict-origin-when-cross-origin';
            frame.src='https://www.youtube-nocookie.com/embed/'+id+'?autoplay=1&playsinline=1';
            player.appendChild(frame);
        } else {
            const video=document.createElement('video');
            video.controls=true;
            video.playsInline=true;
            video.setAttribute('aria-label',b.dataset.curso);
            video.onerror=()=>{pararVideo();aviso.hidden=false;};
            video.src=url.href;
            player.appendChild(video);
            const inicio=video.play();
            if(inicio) inicio.catch(()=>{}); // O aparelho pode exigir outro toque no controle.
        }
        player.hidden=false;
        aviso.hidden=true;
    }
    const acesso=Acesso.preparar(conta=>{
        todos('[data-nome]').forEach(n=>n.textContent=conta.nome);
        todos('[data-email]').forEach(n=>n.textContent=conta.email);
        conectado=true;
        encontros=Discipulado.iniciar(conta,atualizarAvisos,exibirDialogo,normalizar);
        painel=Administracao.iniciar(conta,{normalizar,exibirDialogo,fechar,mostrar,abrirCurso,atualizarAvisos,
            ler,atividades,
            buscar:()=>{if(atual===pesquisa) buscar();},expirar:()=>desmontar(),encontros});
        biblia=Biblia.iniciar(conta,ref=>painel.escolher('b',[ref],true));
        selecionarInicial();
        encontros.sincronizar();
    });
    async function sair(b) {
        b.disabled=true;
        try { await Acesso.sair(); }
        catch(e) {
            b.disabled=false;
            window.alert('Não foi possível encerrar a sessão. Tente novamente.');
            return;
        }
        desmontar();
    }
    function desmontar() {
        if(!conectado) return;
        conectado=false;
        if(painel) painel.encerrar();
        if(biblia) biblia.encerrar();
        biblia=null;
        painel=null;
        encontros.encerrar();
        encontros=null;
        pararVideo();
        document.removeEventListener('click',clicar);
        document.removeEventListener('keydown',tecla);
        window.removeEventListener('hashchange',selecionarInicial);
        if(location.hash) {
            try {history.replaceState(null,'',location.pathname+location.search);} catch(e) {}
        }
        app.parentNode.replaceChild(limpa,app);
        iniciar(false);
    }
    entrada.addEventListener('input', buscar);
    entrada.addEventListener('keydown',e => { if(e.key==='Enter') entrada.blur(); });
    function tecla(e){if(e.key==='Escape') voltar();}
    document.addEventListener('keydown',tecla);
    document.addEventListener('click',clicar);
    function clicar(e) {
        if(!conectado) return;
        if(painel && painel.clicar(e)) return;
        const b=e.target.closest('button');
        if (!b || b.disabled) return;
        const d=b.dataset;
        if ('sair' in d) return sair(b);
        if (d.discipulado) return encontros.detalhe(d.discipulado);
        if (d.curso) return abrirCurso(b);
        if ('fechar' in d) return fechar();
        if ('voltar' in d) return voltar();
        if (d.nav) {
            historico=[];
            return mostrar(d.nav,false);
        }
        if (d.go) return mostrar(d.go,true);
        if (d.busca) {
            origem=d.busca;
            entrada.value='';
            buscar();
            return mostrar('pesquisa',true);
        }
        if ('aba' in d) return selecionarAba(atual,d.aba);
        if ('aviso' in d) return abrirAviso(d.aviso);
        if ('lerTodos' in d) {
            encontros.lerTodos();
            painel.escolher('l',todos('[data-aviso]',notificacoes).map(n=>n.dataset.aviso).filter(id=>!lidos.has(id)),true);
            todos('[data-aviso]',notificacoes).forEach(n => lidos.add(n.dataset.aviso));
            return atualizarAvisos();
        }
        if ('noite' in d) return atual.classList.toggle('noite',alternar(b));
        if (d.fonte) {
            const texto=um('.texto',atual);
            const tam=parseFloat(getComputedStyle(texto).fontSize);
            texto.style.fontSize=Math.min(32,Math.max(12,tam+Number(d.fonte)))+'px';
            if(atual.id==='biblia') atual.style.setProperty('--letra-biblia',texto.style.fontSize);
        }
        if (d.favorito) {
            const ativo=alternar(b);
            painel.escolher('f',[d.favorito],ativo);
            todos('[data-favorito]').filter(f => f.dataset.favorito===d.favorito).forEach(f=>pressionar(f,ativo));
        }
        if ('celebrar' in d) {
            const ativo=alternar(b);
            painel.escolher('c',[d.celebrar],ativo);
            todos('[data-celebrar]').filter(t=>t.dataset.celebrar===d.celebrar).forEach(t=>pressionar(t,ativo));
            todos('[data-conta]').filter(t=>t.dataset.conta===d.celebrar).forEach(t=>t.textContent=Math.max(Number(t.dataset.base),Number(t.textContent)+(ativo?1:-1)));
        }
        if (d.filtrar) {
            const ligado=alternar(b);
            todos('[data-filtrar]',atual).forEach(t=>pressionar(t,ligado && t===b));
            todos('[data-tema]',atual).forEach(t=>t.hidden=ligado && t.dataset.tema!==d.filtrar);
        }
    }
    window.addEventListener('hashchange',selecionarInicial);
    atualizarAvisos();
    mostrar('acesso',false);
    acesso.iniciar(restaurar);
})(true);
