const Discipulado = (function() {
    'use strict';
    const chave='agape.v1.discipulado.', contas='agape.v1.conta.';
    const fuso='America/Sao_Paulo';
    const formato=new Intl.DateTimeFormat('pt-BR',{timeZone:fuso,day:'2-digit',month:'2-digit',year:'numeric',hour:'2-digit',minute:'2-digit',hour12:false});
    function partes(ms) {
        const data={};
        formato.formatToParts(new Date(ms)).forEach(p=>data[p.type]=p.value);
        return data;
    }
    function hoje() {
        const t=partes(Date.now());
        return t.year+'-'+t.month+'-'+t.day;
    }
    function data(ms) {
        const t=partes(ms);
        return t.day+'/'+t.month+'/'+t.year+' às '+t.hour+':'+t.minute;
    }
    const legenda={pendente:'Pendente',aceito:'Aceito',recusado:'Recusado'};
    const vencido=r=>r.estado==='pendente' && r.quando<=Date.now();
    const status=r=>vencido(r)?'Expirado':legenda[r.estado];
    const construir=(id)=>document.getElementById('d-'+id).content.firstElementChild.cloneNode(true);
    const nomeValido=t=>t.replace(/\s+/g,' ').trim();

    // Na prévia só existem as pessoas cadastradas neste navegador.
    function local(eu,normalizar,acao,dados) {
        const chaves=prefixo=>Object.keys(localStorage).filter(k=>k.startsWith(prefixo));
        const ler=k=>JSON.parse(localStorage.getItem(k));
        const escrever=r=>localStorage.setItem(chave+r.id,JSON.stringify(r));
        const texto=t=>nomeValido(normalizar(t));
        const erro=m=>{throw new Error(m);};
        if((!eu.startsWith(contas)&&eu!=='agape.v1.gestor')||!ler(eu)) erro('Entre novamente para continuar.');
        if(acao==='buscar') {
            const q=texto(dados.q);
            if(q.length<2) return [];
            return chaves(contas).filter(k=>k!==eu)
                .map(k=>({id:k,nome:ler(k).nome}))
                .filter(p=>texto(p.nome).includes(q))
                .sort((a,b)=>Number(!texto(a.nome).startsWith(q))-Number(!texto(b.nome).startsWith(q))||texto(a.nome).localeCompare(texto(b.nome)))
                .slice(0,25);
        }
        const todos=chaves(chave).map(ler).filter(Boolean);
        const meus=todos.filter(r=>r.de===eu||r.para===eu);
        const conflito=(a,b,quando)=>todos.some(r=>r.estado==='aceito'&&r.quando===quando&&
            (r.de===a||r.para===a||r.de===b||r.para===b));
        const marcarLido=r=>{
            if(r.para===eu) r.leuConvite=true;
            else if(r.estado!=='pendente') r.leuResposta=true;
            escrever(r);
        };
        if(acao==='marcar') {
            const para=dados.para, quando=Date.parse(dados.horario+':00-03:00');
            if(!para.startsWith(contas)||para===eu||!ler(para)) erro('Escolha outra pessoa cadastrada.');
            if(!Number.isFinite(quando)||quando<=Date.now()) erro('Escolha uma data e um horário futuros.');
            if(meus.some(r=>r.quando===quando && r.estado==='pendente'&&(r.de===para||r.para===para)))
                erro('Já existe um convite para esse dia e horário.');
            if(conflito(eu,para,quando)) erro('Horário indisponível. Escolha outro horário.');
            const id=Array.from(crypto.getRandomValues(new Uint8Array(16)),v=>v.toString(16).padStart(2,'0')).join('');
            const r={id,de:eu,para,quando,criado:Date.now(),estado:'pendente'};
            escrever(r);
            meus.push(r);
        } else if(acao==='responder') {
            const r=meus.find(a=>a.id===dados.id);
            if(!r||r.para!==eu) erro('Este convite não está disponível.');
            if(r.estado!=='pendente'||vencido(r)) erro('Este convite já foi respondido ou expirou.');
            if(!['aceito','recusado'].includes(dados.estado)) erro('Opção inválida.');
            if(dados.estado==='aceito' && conflito(eu,r.de,r.quando)) erro('Horário indisponível. Você pode recusar este convite.');
            r.estado=dados.estado;
            r.resposta=Date.now();
            r.leuConvite=true;
            escrever(r);
        } else if(acao==='ler'||acao==='ler-todos') {
            meus.filter(r=>acao==='ler-todos'||r.id===dados.id).forEach(marcarLido);
        }
        return meus.map(r=>{
            const recebido=r.para===eu, outra=ler(recebido?r.de:r.para);
            return {id:r.id,nome:outra?outra.nome:'Conta indisponível',recebido,quando:r.quando,
                criado:r.criado,resposta:r.resposta||0,estado:r.estado,leu:!!(recebido?r.leuConvite:r.leuResposta)};
        });
    }
    function iniciar(conta,atualizarAvisos,exibirDialogo,normalizar) {
        const id=n=>document.getElementById('d-'+n);
        const tela=document.getElementById('discipulado'), notificacoes=document.getElementById('notificacoes');
        const mural=notificacoes.querySelector('.avisos');
        const busca=id('busca'), dica=id('dica'), resultados=id('resultados');
        const form=id('form'), dia=id('dia'), hora=id('hora'), modal=id('modal');
        let ativo=true, reunioes=[], seqBusca=0, relogio, pessoa=null, aberto=null, enviando=false, revisao=0;
        let emCurso=false, cache=null, operacoes=Promise.resolve();
        const req=async (acao,dados={})=>{
            if(Acesso.remoto) return Acesso.discipulado(conta.id,acao,dados);
            const executar=()=>local(conta.id,normalizar,acao,dados);
            if(navigator.locks && !['listar','buscar'].includes(acao))
                return navigator.locks.request(chave,executar);
            return executar();
        };
        function mensagem(elemento,txt) {
            elemento.textContent=txt;
            elemento.hidden=!txt;
        }
        const notificavel=r=>r.recebido||r.estado!=='pendente';
        const recebidoEm=r=>r.recebido?r.criado:r.resposta;
        function titulo(r) {
            if(vencido(r)) return 'Convite expirado';
            if(!r.recebido) return r.estado==='pendente'?'Convite enviado':'Discipulado '+r.estado;
            return r.estado==='pendente'?'Convite para discipulado':'Discipulado '+r.estado;
        }
        function resumo(r) {
            if(r.recebido) {
                if(vencido(r)) return 'O horário solicitado por '+r.nome+' já passou.';
                if(r.estado==='pendente') return r.nome+' quer marcar um discipulado com você.';
                return 'Você '+(r.estado==='aceito'?'aceitou':'recusou')+' o convite de '+r.nome+'.';
            }
            if(vencido(r)) return 'O horário do convite para '+r.nome+' já passou.';
            if(r.estado==='pendente') return 'Aguardando a resposta de '+r.nome+'.';
            return r.nome+(r.estado==='aceito'?' aceitou':' recusou')+' seu convite para discipulado.';
        }
        function filtrar(lidas) {
            let n=0;
            mural.querySelectorAll('.d-item').forEach(b=>{
                const leu=b.dataset.lido==='true';
                if(!leu) n++;
                b.hidden=lidas!==leu;
            });
            return n;
        }
        function apresentar(lista) {
            if(!ativo) return;
            mensagem(id('falha'),'');
            const versao=JSON.stringify(lista)+lista.filter(vencido).length;
            if(cache===versao) return;
            cache=versao;
            reunioes=lista;
            id('agendados').hidden=!lista.length;
            const agendados=id('lista');
            agendados.textContent='';
            const prioridade=r=>vencido(r)?3:r.estado==='pendente'&&r.recebido?0:r.estado==='pendente'?1:2;
            lista.slice().sort((a,b)=>prioridade(a)-prioridade(b)||b.criado-a.criado).forEach(r=>{
                const item=construir('reuniao');
                item.dataset.discipulado=r.id;
                item.dataset.estado=r.estado;
                item.querySelector('strong').textContent=r.nome;
                item.querySelector('span').textContent=r.recebido && r.estado==='pendente' && !vencido(r)?'Responder':status(r);
                item.querySelector('time').textContent=data(r.quando);
                agendados.appendChild(item);
            });
            mural.querySelectorAll('.d-item').forEach(b=>b.remove());
            const fragmento=document.createDocumentFragment();
            lista.filter(notificavel).sort((a,b)=>recebidoEm(b)-recebidoEm(a)).forEach(r=>{
                const b=construir('item');
                b.dataset.discipulado=r.id;
                b.dataset.lido=String(r.leu);
                b.dataset.termo=titulo(r)+' '+r.nome+' '+r.id;
                b.querySelector('strong').textContent=titulo(r);
                b.querySelector('div').textContent=resumo(r)+' '+data(r.quando)+'.';
                b.querySelector('time').textContent=data(recebidoEm(r));
                fragmento.appendChild(b);
            });
            mural.insertBefore(fragmento,mural.firstChild);
            atualizarAvisos();
            if(!modal.hidden && aberto) preencherModal();
        }
        async function sincronizar() {
            if(!ativo||emCurso||enviando||document.hidden) return;
            emCurso=true;
            const versao=revisao;
            try {
                const lista=await req('listar');
                if(versao===revisao) apresentar(lista);
            } catch(e) {
                if(ativo) mensagem(id('falha'),e.message);
            } finally {emCurso=false;}
        }
        // Não deixe uma confirmação de leitura lenta substituir uma decisão posterior.
        function mudar(acao,dados) {
            ++revisao;
            const tarefa=operacoes.then(async()=>{
                if(!ativo) return;
                const lista=await req(acao,dados);
                ++revisao;
                apresentar(lista);
            });
            operacoes=tarefa.catch(()=>{});
            return tarefa;
        }
        function procurar() {
            const rodada=++seqBusca;
            clearTimeout(relogio);
            const q=nomeValido(busca.value);
            resultados.textContent='';
            mensagem(id('sucesso'),'');
            if(q.length<2) return mensagem(dica,'Digite pelo menos duas letras do nome.');
            mensagem(dica,'Buscando…');
            relogio=setTimeout(async()=>{
                try {
                    const pessoas=await req('buscar',{q});
                    if(!ativo||rodada!==seqBusca) return;
                    mensagem(dica,pessoas.length?(pessoas.length===25?'Digite mais letras para refinar a busca.':''):'Nenhuma pessoa encontrada.');
                    pessoas.forEach(p=>{
                        const b=construir('pessoa');
                        b.querySelector('strong').textContent=p.nome;
                        b.onclick=()=>selecionar(p);
                        resultados.appendChild(b);
                    });
                } catch(e) {if(ativo&&rodada===seqBusca) mensagem(dica,e.message);}
            },180);
        }
        function selecionar(p) {
            pessoa=p;
            id('pesquisar').hidden=!!p;
            form.hidden=!p;
            id('escolhido').textContent=p?p.nome:'';
            mensagem(id('erro'),'');
            form.reset();
            dia.min=hoje();
            dia.max='9999-12-31';
            tela.scrollTop=0;
        }
        busca.oninput=procurar;
        id('trocar').onclick=()=>{selecionar(null);busca.focus();busca.select();};
        form.oninput=()=>mensagem(id('erro'),'');
        form.onsubmit=async e=>{
            e.preventDefault();
            if(!pessoa||enviando) return;
            const horario=dia.value+'T'+hora.value;
            if(!dia.value||!hora.value) return mensagem(id('erro'),'Escolha o dia e o horário.');
            if(!dia.validity.valid||!hora.validity.valid||!(Date.parse(horario+':00-03:00')>Date.now()))
                return mensagem(id('erro'),'Escolha uma data e um horário futuros.');
            enviando=true;
            for(const c of form.elements) c.disabled=true;
            try {
                const nome=pessoa.nome;
                await mudar('marcar',{para:pessoa.id,horario});
                if(!ativo) return;
                selecionar(null);
                busca.value='';
                procurar();
                mensagem(id('sucesso'),'Convite enviado para '+nome+'. Você receberá a resposta nas notificações.');
            } catch(e) {if(ativo) mensagem(id('erro'),e.message);}
            finally {enviando=false;for(const c of form.elements) c.disabled=false;}
        };
        function preencherModal() {
            const r=reunioes.find(a=>a.id===aberto);
            if(!r) return;
            id('titulo').textContent=titulo(r);
            id('texto').textContent=resumo(r);
            modal.querySelector('.d-quando strong').textContent=data(r.quando)+' · Brasília';
            const pode=r.recebido && r.estado==='pendente' && !vencido(r);
            modal.querySelector('.d-decidir').hidden=!pode;
            modal.querySelector('.d-ok').hidden=pode;
        }
        function detalhe(codigo) {
            const r=reunioes.find(a=>a.id===codigo);
            if(!r) return;
            aberto=codigo;
            mensagem(id('mensagem'),'');
            preencherModal();
            exibirDialogo(modal);
            if(notificavel(r)&&!r.leu) marcarLeitura('ler',{id:r.id});
        }
        async function marcarLeitura(acao,dados={}) {
            try {await mudar(acao,dados);}
            catch(e) {if(ativo) mensagem(id('falha'),e.message);}
        }
        modal.querySelectorAll('[data-resposta]').forEach(b=>{
            b.onclick=async()=>{
                if(enviando) return;
                enviando=true;
                const codigo=aberto;
                const botoes=modal.querySelectorAll('button');
                botoes.forEach(c=>c.disabled=true);
                mensagem(id('mensagem'),'');
                try {await mudar('responder',{id:codigo,estado:b.dataset.resposta});}
                catch(e) {
                    if(ativo && aberto===codigo) mensagem(id('mensagem'),e.message);
                    cache=null;
                } finally {
                    enviando=false;
                    botoes.forEach(c=>c.disabled=false);
                    if(cache===null) sincronizar();
                }
            };
        });
        function abrirTela(telaId) {
            if(telaId==='notificacoes' && reunioes.some(r=>notificavel(r)&&!r.leu)) {
                notificacoes.querySelectorAll('[data-aba]').forEach(b=>b.setAttribute('aria-selected',String(b.dataset.aba==='0')));
                atualizarAvisos();
            }
            if(telaId==='discipulado') {
                dia.min=hoje();
                if(busca.value&&!pessoa) procurar();
            }
            if(['discipulado','notificacoes','home'].includes(telaId)) sincronizar();
        }
        function alterado(e) {if(e.key && e.key.startsWith(chave)) sincronizar();}
        const pulso=setInterval(sincronizar,12000);
        window.addEventListener('storage',alterado);
        document.addEventListener('visibilitychange',sincronizar);
        return {abrirTela,sincronizar,filtrar,detalhe,
            lerTodos(){if(reunioes.some(r=>notificavel(r)&&!r.leu)) marcarLeitura('ler-todos');},
            encerrar(){
                ativo=false;
                clearInterval(pulso);
                clearTimeout(relogio);
                window.removeEventListener('storage',alterado);
                document.removeEventListener('visibilitychange',sincronizar);
            }
        };
    }
    return {iniciar};
})();
