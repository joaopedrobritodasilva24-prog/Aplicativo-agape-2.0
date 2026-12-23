const Administracao=(function(){
    'use strict';
    const {el,areas,dataHora,web}=Catalogo;
    const $=(q,n=document)=>n.querySelector(q);
    const $$=(q,n=document)=>Array.from(n.querySelectorAll(q));
    const prefixo='agape.v1.', pub=prefixo+'pub.', inbox=prefixo+'inbox.', encontros=prefixo+'discipulado.';
    const chave=()=>Array.from(crypto.getRandomValues(new Uint8Array(16)),v=>v.toString(16).padStart(2,'0')).join('');
    const gravar=(k,d)=>localStorage.setItem(k,JSON.stringify(d));
    const ler=k=>JSON.parse(localStorage.getItem(k));
    const registros=p=>Object.keys(localStorage).filter(k=>k.startsWith(p)).map(ler).filter(Boolean);
    async function local(conta,acao,d) {
        const eu=ler(conta.id);
        if(!eu||eu.controle!==conta.controle) throw Object.assign(new Error('Sessão encerrada.'),{expirou:true});
        const adm=conta.id===prefixo+'gestor';
        if(acao==='dados') {
            const base={nome:eu.nome,posts:registros(pub)};
            if(!adm) return base;
            const pessoas=Object.keys(localStorage).filter(k=>k.startsWith(prefixo+'conta.')).map(id=>{
                const {nome,email}=ler(id);return {id,nome,email};
            });
            return {...base,pessoas,reunioes:registros(encontros),mensagens:registros(inbox)};
        }
        if(acao==='enviar') {
            const id=chave();
            return gravar(inbox+id,{...d,id,de:conta.id,quando:Date.now()});
        }
        if(!adm) throw new Error('Acesso restrito.');
        if(acao==='publicar') {
            const anterior=ler(pub+d.id);
            if((anterior?anterior.quando:'')!==d.versaoItem) throw new Error('Este item mudou. Abra a publicação novamente.');
            gravar(pub+d.id,{...d,quando:String(Date.now())});
            if(d.mensagem) gravar(inbox+d.mensagem,{...ler(inbox+d.mensagem),concluida:'1'});
            return;
        }
        if(acao==='presenca') {
            const r=ler(encontros+d.id);
            if(!r||r.estado!=='aceito'||Number(r.quando)>Date.now()) throw new Error('Encontro indisponível.');
            r.presenca=d.valor;return gravar(encontros+d.id,r);
        }
        if(acao==='arquivar') return gravar(inbox+d.id,{...ler(inbox+d.id),concluida:'1'});
        if(acao==='excluir') return localStorage.removeItem(inbox+d.id);
        if(['adicionar','editar','remover'].includes(acao)) return Acesso.pessoaLocal(acao,d);
    }
    function botao(titulo,acao,classe='a-opcao') {
        const b=el('button',classe,titulo);b.onclick=acao;return b;
    }
    function campo(pai,titulo,tipo,nome,valor='',opcoes) {
        const l=el('label','a-campo',titulo);
        const c=el(tipo==='textarea'||tipo==='select'?tipo:'input');
        if(c.tagName==='INPUT') c.type=tipo;
        if(tipo==='select') Object.entries(opcoes).forEach(([k,v])=>c.add(new Option(v,k)));
        c.name=nome;
        if(tipo==='checkbox') {c.checked=valor==='1';l.classList.add('a-check');}
        else {c.value=valor||'';if(!['select','date','time'].includes(tipo)) c.maxLength=tipo==='url'?2048:tipo==='textarea'?16000:180;}
        l.append(c);pai.append(l);return c;
    }
    function iniciar(conta,ui) {
        const admin=conta.admin===true, catalogo=Catalogo.iniciar(ui);
        const tela=$('#administracao'), raiz=$('#a-painel');
        $('#a-menu').hidden=!admin;
        const abas=el('div','a-abas'), conteudo=el('div','a-corpo'), aviso=el('div','a-aviso');
        aviso.setAttribute('role','status');aviso.hidden=true;
        let ativo=true, versao='', ciclo=0, ocupado=false, pronto=false, erroRede=false;
        let revisaoCatalogo='', fila=Promise.resolve(), gravando=0;
        let pessoas=[], porPessoa=new Map(), mensagens=[], pagina='resumo', filtro='todos', termo='', area='noticias';
        let interno=false, anterior, timer, resumoAtivo, abaCaixa='novas';
        let painelEmEdicao=false;
        const nomes={resumo:'Resumo',publicar:'Publicar',pessoas:'Pessoas',caixa:'Mensagens'};
        const tipos={oracao:'Pedido de oração',testemunho:'Testemunho',contato:'Contato'};
        const req=(acao,d={})=>Acesso.remoto?Acesso.painel(conta.id,acao,d):local(conta,acao,d);
        function mensagem(t,erro=false) {
            aviso.textContent=t;aviso.hidden=!t;aviso.classList.toggle('a-erro',erro);
        }
        function falha(e) {
            if(e.name==='QuotaExceededError') return 'Espaço local esgotado. Use uma imagem menor ou um link HTTPS.';
            return e.name==='AbortError'||e.name==='TypeError'?'Falha de conexão. Tente novamente.':e.message;
        }
        function expirar(e) {
            if(e.expirou && ativo) {ui.expirar();return true;}
            return false;
        }
        async function sincronizar() {
            const numero=++ciclo;
            const dados=await req('dados',{catalogo:revisaoCatalogo});
            if(!ativo||numero!==ciclo) return;
            if(dados.nome!==conta.nome) {
                conta.nome=dados.nome;$$('[data-nome]').forEach(n=>n.textContent=dados.nome);
            }
            if(dados.posts) {
                catalogo.aplicar(dados.posts);
                revisaoCatalogo=dados.catalogo||'';
            }
            if(dados.escolhas&&gravando===0) ui.atividades(dados.escolhas,dados.totais);
            if(!pronto||versao!==dados.versao||!Acesso.remoto) ui.encontros.sincronizar();
            versao=dados.versao||'';
            pronto=true;
            if(erroRede) {mensagem('');erroRede=false;}
            if(admin) {
                pessoas=dados.pessoas.sort((a,b)=>a.nome.localeCompare(b.nome,'pt-BR'));
                porPessoa=new Map();
                for(const r of dados.reunioes.sort((a,b)=>Number(b.quando)-Number(a.quando))) {
                    for(const id of [r.de,r.para]) {
                        if(!porPessoa.has(id))porPessoa.set(id,[]);
                        porPessoa.get(id).push(r);
                    }
                }
                mensagens=dados.mensagens.sort((a,b)=>Number(b.quando)-Number(a.quando));
                if(!interno&&!ocupado&&!tela.hidden) renderizar(true);
                else if(interno&&resumoAtivo&&!painelEmEdicao&&!ocupado&&!tela.hidden) resumoAtivo();
            }
        }
        function escolher(tipo,itens,ligado) {
            if(!Acesso.remoto||!itens.length) return;
            gravando++;
            fila=fila.then(async()=>{
                if(!ativo)return;
                try {
                    for(let i=0;i<itens.length;i+=100) {
                        if(!ativo) break;
                        await req('escolher',{tipo,itens:itens.slice(i,i+100).join(','),ativo:ligado?'1':'0'});
                    }
                } catch(e) {
                    if(ativo && !expirar(e)) Atualizacao.informar('Não foi possível salvar esta ação. Tente novamente.');
                } finally {
                    if(--gravando===0&&ativo) retomar();
                }
            });
        }
        async function acompanhar() {
            if(!ativo||!Acesso.remoto) return;
            let espera=0;
            try {
                if(!pronto||erroRede) await sincronizar();
                if(!ativo) return;
                const resposta=await req('esperar',{versao});
                if(ativo&&resposta.versao!==versao) await sincronizar();
            } catch(e) {
                if(expirar(e)||!ativo) return;
                erroRede=true;espera=2500;
                if(admin) mensagem('Sem conexão. Tentando reconectar…',true);
            }
            if(ativo) timer=setTimeout(acompanhar,espera);
        }
        function retomar() {
            if(ativo&&!document.hidden) sincronizar().catch(e=>{if(!expirar(e)&&admin) mensagem(falha(e),true);});
        }
        function armazenamento(e) {if(!e.key||e.key.startsWith(prefixo)) retomar();}
        async function salvar(acao,d,ok,destino,alerta=aviso) {
            if(ocupado) return;
            ocupado=true;alerta.hidden=true;
            const travar=$$('button:not(:disabled)',tela);
            travar.forEach(b=>b.disabled=true);
            try {
                const fazer=()=>req(acao,d);
                if(!Acesso.remoto&&navigator.locks) await navigator.locks.request(encontros,fazer);else await fazer();
                if(!ativo)return;
                await sincronizar();
                if(!ativo)return;
                if(destino) destino();
                if(alerta===aviso) mensagem(ok);
                else {alerta.classList.remove('a-erro');alerta.textContent=ok;alerta.hidden=false;}
            } catch(e) {
                if(expirar(e)||!ativo)return;
                alerta.classList.add('a-erro');alerta.hidden=false;alerta.textContent=falha(e);
                alerta.scrollIntoView({block:'nearest'});
            } finally {ocupado=false;travar.forEach(b=>b.disabled=false);}
        }
        function trocar(p) {
            pagina=p;interno=false;resumoAtivo=null;painelEmEdicao=false;
            mensagem('');renderizar();tela.scrollTop=0;
        }
        function sub(titulo,volta,edicao=true) {
            interno=true;painelEmEdicao=edicao;anterior=volta;mensagem('');
            abas.hidden=true;tela.scrollTop=0;
            const b=botao('‹ Voltar',volta,'a-voltar');
            conteudo.replaceChildren(b,el('h1','',titulo));
        }
        const historico=id=>porPessoa.get(id)||[];
        const agora=()=>Date.now();
        const pendente=r=>r.estado==='pendente'&&Number(r.quando)>agora();
        const agendado=r=>r.estado==='aceito'&&Number(r.quando)>agora();
        const feito=r=>r.estado==='aceito'&&r.presenca==='sim'&&Number(r.quando)>=agora()-30*86400000;
        const conferir=r=>r.estado==='aceito'&&!r.presenca&&Number(r.quando)<=agora();
        function situacao(p) {
            const rs=historico(p.id);
            const presente=rs.some(feito), futuro=rs.some(agendado);
            return {todos:true,ativos:presente||futuro,sem:!presente&&!futuro,confirmados:futuro,
                realizados:presente,pendentes:rs.some(pendente),verificar:rs.some(conferir)};
        }
        const grupos={todos:'Todos os cadastros',ativos:'Em discipulado',sem:'Sem discipulado ativo',confirmados:'Com horário confirmado',
            realizados:'Participaram em 30 dias',pendentes:'Com convite pendente',verificar:'Presença a confirmar'};
        function verPessoas(k) {filtro=k;termo='';trocar('pessoas');}
        function resumo() {
            const dados=pessoas.map(situacao);
            const n=k=>dados.filter(p=>p[k]).length;
            const carta=el('div','cartao a-destaque'), q=n('ativos');
            const percentual=pessoas.length?Math.round(q/pessoas.length*100):0;
            carta.append(el('h2','','Discipulado'),el('strong','a-percentual',percentual+'%'),
                el('p','',q+' de '+pessoas.length+' pessoas em discipulado'));
            const barra=el('div','trilho'), nivel=el('div');nivel.style.width=percentual+'%';barra.append(nivel);
            carta.append(barra,el('small','','Conta quem tem horário confirmado no futuro ou presença registrada nos últimos 30 dias. Cada pessoa conta uma vez.'));
            const grade=el('div','dupla a-metricas');
            for(const k of ['ativos','sem','pendentes','verificar']) {
                const b=botao('',()=>verPessoas(k),'cartao a-metrica');
                b.append(el('b','',n(k)),el('span','',grupos[k]));grade.append(b);
            }
            conteudo.append(carta,grade,botao('Ver todas as pessoas',()=>verPessoas('todos'),'a-opcao a-largo'));
            const novos=mensagens.filter(m=>!m.concluida).length;
            conteudo.append(el('h2','a-secao','Acesso rápido'));
            const atalhos=el('div','cartao a-atalhos');
            for(const [titulo,fn] of [['Nova publicação',()=>{area='noticias';trocar('publicar');editor();}],
                ['Adicionar evento',()=>{area='agenda';trocar('publicar');editor();}],
                ['Gerenciar cursos',()=>{area='trilhas';trocar('publicar');}],
                ['Mensagens novas ('+novos+')',()=>{abaCaixa='novas';trocar('caixa');}]]) {
                const b=botao(titulo,fn,'a-linha');b.append(el('span','a-seta','›'));atalhos.append(b);
            }
            conteudo.append(atalhos,botao('Ver aplicativo',()=>ui.mostrar('home',false),'a-largo a-opcao'));
        }
        function listaPessoas() {
            const busca=campo(conteudo,'Buscar pessoa','search','buscar',termo);
            busca.placeholder='Nome ou e-mail';
            const selecionar=campo(conteudo,'Discipulado','select','filtro',filtro,grupos);
            const topo=el('div','a-topo'),total=el('h2'), lista=el('div','a-lista');
            topo.append(total,botao('+ Adicionar',()=>editarPessoa(),'principal'));
            conteudo.append(topo,lista);
            function aplicar() {
                const selecionadas=pessoas.filter(p=>situacao(p)[filtro]&&ui.normalizar(p.nome+' '+p.email).includes(ui.normalizar(termo)));
                total.textContent=selecionadas.length+(selecionadas.length===1?' pessoa':' pessoas');
                lista.replaceChildren();
                for(const p of selecionadas) {
                    const s=situacao(p);
                    const b=botao('',()=>detalhes(p.id),'cartao a-card');
                    const estado=s.realizados?'Participou':s.confirmados?'Agendado':s.verificar?'Verificar presença':s.pendentes?'Pendente':'Sem discipulado ativo';
                    b.append(el('b','',p.nome),el('small','',p.email),el('span',s.ativos?'a-tag verde':'a-tag',estado));lista.append(b);
                }
                if(!selecionadas.length)lista.append(el('p','a-vazio','Nenhuma pessoa encontrada.'));
            }
            busca.oninput=()=>{termo=busca.value;aplicar();};selecionar.onchange=()=>{filtro=selecionar.value;aplicar();};
            aplicar();
        }
        const pessoa=id=>pessoas.find(p=>p.id===id);
        function detalhes(id) {
            const p=pessoa(id);if(!p) return trocar('pessoas');
            sub('Cadastro',()=>trocar('pessoas'),false);
            resumoAtivo=()=>{const pos=tela.scrollTop;detalhes(id);tela.scrollTop=pos;};
            const ficha=el('div','cartao a-bloco');
            ficha.append(el('h2','',p.nome),el('p','a-suave',p.email),
                botao('Editar cadastro',()=>editarPessoa(p),'principal'),botao('Remover pessoa',()=>remover(p),'a-excluir'));
            conteudo.append(ficha,el('h2','a-secao','Histórico de discipulado'));
            const lista=historico(id);
            if(!lista.length) conteudo.append(el('p','a-vazio','Nenhum convite registrado.'));
            for(const r of lista) {
                const caixa=el('div','cartao a-bloco');
                const de=r.de===id, outro=pessoa(de?r.para:r.de);
                const estado=r.estado==='recusado'?'Recusado':agendado(r)?'Agendado':pendente(r)?'Pendente':
                    r.estado==='pendente'?'Expirado':r.presenca==='sim'?'Realizado':r.presenca==='nao'?'Não realizado':'Presença a confirmar';
                caixa.append(el('b','',(de?'Discipulador':'Discípulo')+' · '+(outro?outro.nome:'Administrador')),
                    el('p','a-suave',dataHora(r.quando)+' · Brasília'),el('span','a-tag',estado));
                if(r.estado==='aceito'&&Number(r.quando)<=agora()) {
                    const sel=campo(caixa,'O encontro aconteceu?','select','presenca',r.presenca,{'':'A confirmar',sim:'Sim',nao:'Não'});
                    sel.onchange=()=>salvar('presenca',{id:r.id,valor:sel.value},'Presença atualizada.',()=>detalhes(id));
                }
                conteudo.append(caixa);
            }
        }
        function editarPessoa(p) {
            const volta=()=>p?detalhes(p.id):trocar('pessoas');
            sub(p?'Editar cadastro':'Adicionar pessoa',volta);
            const f=el('form','cartao a-bloco');
            const nome=campo(f,'Nome completo','text','nome',p&&p.nome);nome.required=true;nome.maxLength=100;
            const email=campo(f,'E-mail','email','email',p&&p.email);email.required=true;email.maxLength=254;
            const senha=campo(f,p?'Nova senha (opcional)':'Senha inicial','password','senha');
            senha.required=!p;senha.minLength=8;senha.maxLength=128;senha.autocomplete='new-password';
            senha.placeholder='Mínimo de 8 caracteres';
            if(p) f.append(el('small','a-suave','Mudar o e-mail ou a senha encerra as sessões dessa pessoa.'));
            const b=el('button','principal',p?'Salvar alterações':'Criar cadastro');b.type='submit';f.append(b);
            f.onsubmit=e=>{
                e.preventDefault();
                if(!nome.value.trim()) return mensagem('Informe o nome.',true);
                salvar(p?'editar':'adicionar',{id:p?p.id:'',versaoPessoa:p?p.revisao:'',nome:nome.value.trim(),email:email.value.trim().toLowerCase(),senha:senha.value},
                    p?'Cadastro atualizado.':'Pessoa cadastrada.',()=>verPessoas('todos'));
            };
            conteudo.append(f);
        }
        function remover(p) {
            sub('Remover pessoa',()=>detalhes(p.id));
            const f=el('div','cartao a-bloco');
            f.append(el('h2','',p.nome),el('p','',p.email),
                el('p','a-suave','A conta perderá o acesso. O cadastro, as mensagens privadas e os encontros vinculados serão excluídos, inclusive do histórico da outra pessoa. Essa ação é permanente.'));
            const email=campo(f,'Digite o e-mail para confirmar','email','confirmar');
            const b=botao('Confirmar remoção',()=>salvar('remover',{id:p.id,email:p.email,versaoPessoa:p.revisao},'Pessoa removida.',()=>verPessoas('todos')),'principal a-perigo');
            b.disabled=true;email.oninput=()=>b.disabled=email.value.trim().toLowerCase()!==p.email;
            f.append(b,botao('Cancelar',()=>detalhes(p.id),'a-largo a-opcao'));conteudo.append(f);
        }

        function capa(){return ['capa','tv'].includes(area);}
        function publicacoes() {
            const tipo=campo(conteudo,'Onde publicar','select','area',area,areas);
            tipo.onchange=()=>{area=tipo.value;trocar('publicar');};
            const lista=catalogo.lista(area);
            const criar=botao(({trilhas:'+ Adicionar curso',agenda:'+ Adicionar evento',avisos:'+ Criar notificação'})[area]||'+ Nova publicação',()=>editor(),'principal');
            if(!capa()||!lista.length) conteudo.append(criar);
            conteudo.append(el('h2','a-secao',areas[area]+' · '+lista.length));
            for(const p of lista) {
                const b=botao('',()=>editor(p),'cartao a-publicacao');
                if(p.imagem) b.append(catalogo.arte(p));
                const bloco=el('div');
                bloco.append(el('b','',p.titulo),el('small','',p.oculto==='1'?'Oculto':p.data?p.data.split('-').reverse().join('/')+' '+(p.hora||''):p.area==='trilhas'&&!p.link?'Sem vídeo':'Publicado'));
                b.append(bloco,el('span','a-seta','›'));conteudo.append(b);
            }
            if(!lista.length) conteudo.append(el('p','a-vazio','Nenhuma publicação nesta área.'));
        }
        async function lerFoto(arquivo) {
            if(!arquivo||!/^image\/(jpeg|png|webp)$/.test(arquivo.type)||arquivo.size>16000000) throw new Error('Escolha uma foto JPG, PNG ou WebP de até 16 MB.');
            const url=URL.createObjectURL(arquivo);
            try {
                const i=new Image();
                await new Promise((resolve,reject)=>{i.onload=resolve;i.onerror=()=>reject(new Error('Não foi possível abrir a imagem.'));i.src=url;});
                const canvas=el('canvas'),ctx=canvas.getContext('2d');
                const f=Math.min(1,1280/Math.max(i.width,i.height));
                canvas.width=Math.max(1,Math.round(i.width*f));canvas.height=Math.max(1,Math.round(i.height*f));
                ctx.fillStyle='white';ctx.fillRect(0,0,canvas.width,canvas.height);ctx.drawImage(i,0,0,canvas.width,canvas.height);
                for(const qualidade of [.86,.72,.56,.4]) {
                    const v=canvas.toDataURL('image/jpeg',qualidade);
                    if(v.length<=700000)return v;
                }
                throw new Error('Escolha uma imagem menor.');
            } finally {URL.revokeObjectURL(url);}
        }
        function editor(p={},m=null) {
            const voltar=()=>trocar(m?'caixa':'publicar');
            const editar=!!p.id;
            sub((editar?'Editar':'Publicar')+' · '+areas[area],voltar);
            const f=el('form','cartao a-bloco');
            const campos={};
            const criar=(ch,tit,tipo='text',opts)=>campos[ch]=campo(f,tit,tipo,ch,p[ch],opts);
            const titulo=criar('titulo',area==='testemunhos'?'Nome de quem testemunhou':area==='trilhas'?'Nome do curso':'Título');
            titulo.required=true;
            if(area==='testemunhos') criar('tema','Área','select',Object.fromEntries(catalogo.temas.map(t=>[t,t]))).value=p.tema||'Outros';
            if(area==='palavras') {
                criar('autor','Pregador ou autor');
                criar('destaque','Destacar na Home e em Palavras','checkbox').checked=!editar||p.destaque==='1';
            }
            if(['agenda','aovivo'].includes(area)) {
                const grade=el('div','dupla a-data');
                for(const [k,tipo,rot] of [['data','date','Dia'],['hora','time','Horário']]) {
                    campos[k]=campo(grade,rot,tipo,k,p[k]);campos[k].required=area==='agenda';
                }
                f.append(grade,el('small','a-suave','Horário de Brasília'));
                if(area==='agenda') {criar('local','Local');criar('inscricao','Inscrições abertas','checkbox');}
            }
            if(!['trilhas','tv'].includes(area)) {
                const texto=criar('texto',area==='testemunhos'?'Testemunho':'Texto','textarea');
                texto.required=['avisos','testemunhos','biblia','leituras'].includes(area);
                if(area==='biblia') texto.rows=10;
            }
            if(!['biblia','testemunhos'].includes(area)) {
                const video=['trilhas','aovivo','tv','palavras'].includes(area);
                const link=criar('link',video?'Vídeo do YouTube ou link direto':area==='agenda'?'Link de inscrição':area==='downloads'?'Link do arquivo':'Link (opcional)','url');
                link.placeholder='https://';link.required=area==='downloads';
                if(video) f.append(el('small','a-suave','Cole o endereço HTTPS do vídeo. Sem link, o curso ficará sem reprodução.'));
            }
            let imagem=p.imagem||'', lendo=false;
            if(!['biblia','testemunhos'].includes(area)) {
                const previa=el('div','a-previa'),file=el('input');
                file.type='file';file.accept='image/jpeg,image/png,image/webp';file.hidden=true;
                const url=campo(f,'Imagem de capa por link ou arquivo','url','foto',web(imagem)?imagem:'');
                url.placeholder='https://';
                const limpar=botao('Remover foto',()=>{imagem='';url.value='';file.value='';atualizar();},'a-excluir');
                function atualizar() {
                    previa.replaceChildren();
                    if(imagem) previa.append(catalogo.arte({titulo:titulo.value,imagem}));
                    limpar.hidden=!imagem;
                }
                atualizar();
                const escolher=botao('Escolher imagem',()=>file.click(),'a-opcao');
                file.onchange=async()=>{
                    if(!file.files[0])return;
                    lendo=true;escolher.textContent='Preparando…';mensagem('');
                    try {imagem=await lerFoto(file.files[0]);url.value='';atualizar();}
                    catch(e) {mensagem(falha(e),true);}
                    finally {lendo=false;escolher.textContent='Escolher imagem';}
                };
                url.onchange=()=>{imagem=url.value.trim();atualizar();};
                const botoes=el('div','a-topo');botoes.append(escolher,limpar);
                f.append(file,botoes,previa);
            }
            criar('oculto','Ocultar dos membros','checkbox');
            const enviar=el('button','principal',editar?'Salvar alterações':'Publicar');enviar.type='submit';f.append(enviar);
            const id=p.id||(capa()?area+'-0':area+'-n'+chave());
            const base={id,area,versaoItem:p.quando||''};
            const erro=el('p','a-erro');erro.setAttribute('role','alert');f.append(erro);
            f.onsubmit=async e=>{
                e.preventDefault();
                if(lendo||ocupado)return;
                const d={...base,imagem};
                for(const [k,c] of Object.entries(campos)) d[k]=c.type==='checkbox'?(c.checked?'1':''):c.value.trim();
                if(!d.titulo||campos.texto&&campos.texto.required&&!d.texto) {erro.textContent='Confira os campos obrigatórios.';return;}
                if(d.link&&!web(d.link)||imagem&&!web(imagem)&&!imagem.startsWith('data:image/')&&!imagem.startsWith('im-')) {
                    erro.textContent='Use endereços HTTPS válidos.';return;
                }
                if(m&&m.id) d.mensagem=m.id;
                await salvar('publicar',d,d.oculto?'Salvo como oculto.':'Publicação salva.',()=>trocar('publicar'));
            };
            if(editar&&!capa()) {
                const rem=botao('Excluir publicação',()=>{
                    rem.hidden=true;
                    const certeza=el('div','a-confirmar');
                    certeza.append(el('p','','Excluir esta publicação para todos?'),
                        botao('Excluir para todos',()=>salvar('publicar',{...base,removido:'1'},'Publicação removida.',voltar),'principal a-perigo'),
                        botao('Cancelar',()=>{certeza.remove();rem.hidden=false;},'a-largo a-opcao'));
                    f.append(certeza);certeza.scrollIntoView({block:'nearest'});
                },'a-excluir');
                f.append(rem);
            }
            conteudo.append(f);
        }
        function caixa() {
            const seletor=campo(conteudo,'Mensagens recebidas','select','caixa',abaCaixa,{novas:'Novas',arquivadas:'Arquivadas'});
            seletor.onchange=()=>{abaCaixa=seletor.value;trocar('caixa');};
            const lista=mensagens.filter(m=>!!m.concluida===(abaCaixa==='arquivadas'));
            if(!lista.length) conteudo.append(el('p','a-vazio','Nenhuma mensagem nesta lista.'));
            for(const m of lista) {
                const c=el('article','cartao a-bloco');
                const quem=pessoa(m.de)||{nome:'Administrador',email:''};
                c.append(el('span','a-tag',tipos[m.tipo]),el('h2','',m.titulo),el('p','a-texto',m.texto),
                    el('p','a-suave',quem.nome+' · '+quem.email),el('small','',dataHora(m.quando)));
                if(!m.concluida) {
                    if(m.tipo==='testemunho') c.append(botao('Revisar para publicar',()=>{
                        area='testemunhos';editor({titulo:quem.nome,tema:m.titulo,texto:m.texto},m);
                    },'principal'));
                    c.append(botao('Arquivar',()=>salvar('arquivar',{id:m.id},'Mensagem arquivada.',()=>trocar('caixa')),'a-opcao a-largo'));
                }
                const apagar=botao('Excluir mensagem',()=>{
                    apagar.textContent='Confirmar exclusão';
                    apagar.onclick=()=>salvar('excluir',{id:m.id},'Mensagem excluída.',()=>trocar('caixa'));
                },'a-excluir');
                c.append(apagar);conteudo.append(c);
            }
        }
        function renderizar(preservar=false) {
            if(!admin)return;
            const rolagem=tela.scrollTop, ativoCampo=preservar&&conteudo.contains(document.activeElement)?document.activeElement:null;
            const pos=ativoCampo&&ativoCampo.selectionStart;
            abas.hidden=false;abas.replaceChildren();
            for(const [ch,n] of Object.entries(nomes)) {
                const b=botao(n,()=>trocar(ch),'');b.dataset.pagina=ch;
                if(ch===pagina)b.setAttribute('aria-current','page');
                abas.append(b);
            }
            conteudo.replaceChildren();
            if(!pronto)conteudo.append(el('p','a-vazio','Carregando…'));
            else ({resumo,publicar:publicacoes,pessoas:listaPessoas,caixa})[pagina]();
            if(preservar) {
                if(ativoCampo&&ativoCampo.name==='buscar') {
                    const busca=$('[name=buscar]',conteudo);busca.focus({preventScroll:true});busca.setSelectionRange(pos,pos);
                }
                tela.scrollTop=rolagem;
            }
        }


        function prepararMensagens() {
            for(const tipo of ['oracao','contato']) {
                const f=$('#'+tipo+' .formulario'), titulo=$('select,input[type=text]',f),texto=$('textarea',f),b=$('.principal',f);
                const situacao=el('p','a-retorno');situacao.setAttribute('role','status');situacao.hidden=true;f.append(situacao);
                texto.maxLength=6000;
                if(tipo==='oracao') {
                    titulo.disabled=false;titulo.options[0].value='';
                    for(const t of catalogo.temas) titulo.add(new Option(t,t));
                } else titulo.maxLength=180;
                function validar(){b.disabled=!titulo.value.trim()||!texto.value.trim();}
                f.oninput=validar;f.onchange=validar;
                b.onclick=async()=>{
                    const whats=$('input[type=checkbox]',f);
                    const assunto=titulo.value.trim()+(whats&&whats.checked?' · contato autorizado':'');
                    b.disabled=true;
                    await salvar('enviar',{tipo,titulo:assunto,texto:texto.value.trim()},'Enviado à administração.',()=>{
                        titulo.value='';texto.value='';if(whats)whats.checked=false;
                    },situacao);
                    validar();
                };
            }
            const contar=$('[data-fixo=testemunhos]');
            contar.disabled=false;
            contar.onclick=()=>{
                const modal=el('div','fundo a-modal'),f=el('div','dialogo');
                modal.setAttribute('role','dialog');modal.append(f);
                const alerta=el('p','a-retorno');
                f.append(el('h1','','Testemunhar'),el('p','','Seu relato e seu nome poderão aparecer no aplicativo após aprovação.'));
                const tema=campo(f,'Área','select','tema','Outros',Object.fromEntries(catalogo.temas.map(t=>[t,t])));
                const texto=campo(f,'Seu testemunho','textarea','texto');texto.maxLength=6000;
                const b=botao('Enviar para aprovação',()=>salvar('enviar',{tipo:'testemunho',titulo:tema.value,texto:texto.value.trim()},
                    'Testemunho enviado para aprovação.',()=>{b.hidden=true;tema.disabled=true;texto.disabled=true;},alerta),'principal');
                b.disabled=true;texto.oninput=()=>b.disabled=!texto.value.trim();
                const fechar=el('button','a-largo a-opcao','Fechar');fechar.dataset.fechar='';
                f.append(b,alerta,fechar);ui.exibirDialogo(modal);
            };
        }
        function teclas(e) {
            if((e.key==='Enter'||e.key===' ')&&e.target.matches('article[data-publicacao],div[data-publicacao][role=button]')) {
                e.preventDefault();e.target.click();
            }
        }
        const atualizarTempo=admin?setInterval(()=>{
            if(!ativo||tela.hidden||ocupado||document.hidden||painelEmEdicao)return;
            if(!interno&&pagina==='resumo')renderizar(true);
            else if(interno&&resumoAtivo)resumoAtivo();
        },60000):null;
        prepararMensagens();
        if(admin) {raiz.append(abas,aviso,conteudo);renderizar();}
        if(Acesso.remoto) acompanhar();
        else {window.addEventListener('storage',armazenamento);retomar();}
        document.addEventListener('visibilitychange',retomar);
        document.addEventListener('keydown',teclas);
        return {admin,escolher,
            abrir(id) {
                if(id==='administracao'&&admin&&!interno) renderizar(true);
                if(id==='administracao'||id==='mais')retomar();
            },
            voltar(){if(!interno)return false;if(!ocupado)anterior();return true;},
            clicar(e){return catalogo.clicar(e);},
            encerrar(){
                ativo=false;clearTimeout(timer);clearInterval(atualizarTempo);
                document.removeEventListener('visibilitychange',retomar);
                document.removeEventListener('keydown',teclas);
                window.removeEventListener('storage',armazenamento);
            }
        };
    }
    return {iniciar};
})();

