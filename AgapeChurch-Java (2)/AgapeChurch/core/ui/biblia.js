// Referências USFM. Os textos das traduções são servidos exclusivamente pelo YouVersion.
const Biblia = (() => {
    'use strict';
    const edicoes={
        NVT:{id:1930,nome:'Nova Versão Transformadora'},
        NVI:{id:129,nome:'Nova Versão Internacional · 2023'}
    };
    const livros=[
        ['GEN','Gênesis',50],['EXO','Êxodo',40],['LEV','Levítico',27],['NUM','Números',36],
        ['DEU','Deuteronômio',34],['JOS','Josué',24],['JDG','Juízes',21],['RUT','Rute',4],
        ['1SA','1 Samuel',31],['2SA','2 Samuel',24],['1KI','1 Reis',22],['2KI','2 Reis',25],
        ['1CH','1 Crônicas',29],['2CH','2 Crônicas',36],['EZR','Esdras',10],['NEH','Neemias',13],
        ['EST','Ester',10],['JOB','Jó',42],['PSA','Salmos',150],['PRO','Provérbios',31],
        ['ECC','Eclesiastes',12],['SNG','Cântico dos Cânticos',8],['ISA','Isaías',66],['JER','Jeremias',52],
        ['LAM','Lamentações',5],['EZK','Ezequiel',48],['DAN','Daniel',12],['HOS','Oseias',14],
        ['JOL','Joel',3],['AMO','Amós',9],['OBA','Obadias',1],['JON','Jonas',4],
        ['MIC','Miqueias',7],['NAM','Naum',3],['HAB','Habacuque',3],['ZEP','Sofonias',3],
        ['HAG','Ageu',2],['ZEC','Zacarias',14],['MAL','Malaquias',4],
        ['MAT','Mateus',28],['MRK','Marcos',16],['LUK','Lucas',24],['JHN','João',21],
        ['ACT','Atos',28],['ROM','Romanos',16],['1CO','1 Coríntios',16],['2CO','2 Coríntios',13],
        ['GAL','Gálatas',6],['EPH','Efésios',6],['PHP','Filipenses',4],['COL','Colossenses',4],
        ['1TH','1 Tessalonicenses',5],['2TH','2 Tessalonicenses',3],['1TI','1 Timóteo',6],
        ['2TI','2 Timóteo',4],['TIT','Tito',3],['PHM','Filemom',1],['HEB','Hebreus',13],
        ['JAS','Tiago',5],['1PE','1 Pedro',5],['2PE','2 Pedro',3],['1JN','1 João',5],
        ['2JN','2 João',1],['3JN','3 João',1],['JUD','Judas',1],['REV','Apocalipse',22]
    ];
    function iniciar(conta,guardar) {
        const painel=document.getElementById('biblia');
        const $=s=>painel.querySelector(s);
        const livro=$('#b-livro'), cap=$('#b-capitulo'), link=$('#b-ler'), grade=$('.b-grade');
        const artigo=$('#b-leitura'), versos=$('#b-versos'), status=$('#b-status');
        const botoes=Array.from(painel.querySelectorAll('[data-versao]'));
        const chave='agape.biblia.1.'+conta.id;
        const integrado=Acesso.remoto && document.querySelector('main').dataset.biblia==='api';
        let atual='NVT', pos=0, numero=1, pedido=0, espera, montado=false;
        try {
            const salvo=JSON.parse(localStorage.getItem(chave));
            if(salvo && botoes.some(b=>b.dataset.versao===salvo.versao)) {
                atual=salvo.versao;
                pos=Math.max(0,livros.findIndex(l=>l[0]===salvo.livro));
                if(Number.isInteger(salvo.capitulo) && salvo.capitulo>0 && salvo.capitulo<=livros[pos][2])
                    numero=salvo.capitulo;
            }
        } catch(e) { /* A navegação também funciona sem armazenamento. */ }
        function endereco(n) {
            return 'https://www.bible.com/pt/bible/'+edicoes[atual].id+'/'+livros[pos][0]+'.'+n+'.'+atual;
        }
        function cancelar() {
            ++pedido;
            clearTimeout(espera);
        }
        function indice() {
            const [codigo,nome,max]=livros[pos];
            if(grade.dataset.lista!==codigo+atual) {
                grade.dataset.lista=codigo+atual;
                $('#b-indice h2').textContent='Capítulos de '+nome;
                grade.textContent='';
                for(let n=1;n<=max;n++) {
                    const a=document.createElement('a');
                    a.href=endereco(n);
                    a.rel='noopener noreferrer';
                    a.target='_blank';
                    a.textContent=n;
                    a.setAttribute('aria-label','Ler '+nome+' '+n+' na '+atual);
                    a.onclick=()=>{numero=n;atualizar(false);};
                    grade.appendChild(a);
                }
            }
            const antes=grade.querySelector('[aria-current]');
            if(antes) antes.removeAttribute('aria-current');
            grade.children[numero-1].setAttribute('aria-current','true');
        }
        function referencia() {
            livro.selectedIndex=pos;
            if(cap.dataset.codigo!==livros[pos][0]) {
                cap.dataset.codigo=livros[pos][0];
                cap.options.length=0;
                for(let n=1;n<=livros[pos][2];n++) cap.add(new Option(n,n));
            }
            cap.value=String(numero);
            $('#b-anterior').disabled=pos===0 && numero===1;
            $('#b-proximo').disabled=pos===livros.length-1 && numero===livros[pos][2];
            $('#b-edicao').textContent=edicoes[atual].nome;
            link.href=endereco(numero);
            link.querySelector('span').textContent='Ler '+livros[pos][1]+' '+numero;
            link.setAttribute('aria-label',link.textContent+' na '+atual+' pelo YouVersion');
        }
        // Um pedido anterior nunca pode sobrescrever uma troca de capítulo, versão ou conta.
        async function carregar(id,dados) {
            const texto=v=>typeof v==='string'?v.trim():'';
            try {
                const resposta=await Acesso.biblia(conta.id,dados);
                if(id!==pedido) return;
                const v=resposta.versao||{}, p=resposta.passagem||{};
                const credito=texto(v.copyright)||texto(v.promotional_content);
                if(!credito || !texto(p.content) || (v.id!=null && Number(v.id)!==edicoes[atual].id) ||
                    (p.id && p.id!==dados.livro+'.'+dados.capitulo)) throw new Error();
                $('article#b-leitura h1').textContent=livros[pos][1]+' '+numero+' · '+atual;
                versos.textContent=p.content.trim();
                $('#b-leitura footer').textContent=credito;
                status.textContent='Texto fornecido pelo YouVersion';
                link.querySelector('span').textContent='Abrir no YouVersion';
                artigo.hidden=false;
            } catch(e) {
                if(id!==pedido) return;
                status.textContent='Texto indisponível aqui. Abra o capítulo no YouVersion.';
                indice();
                $('#b-indice').hidden=false;
            }
        }
        let pendente=null;
        function atualizar(subir=true,alterado=true) {
            cancelar();
            if(subir) painel.scrollTop=0;
            const dados={versao:atual,livro:livros[pos][0],capitulo:numero};
            if(alterado && Acesso.remoto) {
                pendente=null;
                guardar([atual,dados.livro,numero].join(':'));
            }
            try {localStorage.setItem(chave,JSON.stringify(dados));} catch(e) {}
            const igreja=atual==='igreja';
            botoes.forEach(b=>b.setAttribute('aria-pressed',String(b.dataset.versao===atual)));
            $('#b-online').hidden=igreja;
            $('#b-igreja').hidden=!igreja;
            $('#b-atualizar').hidden=igreja||!integrado;
            artigo.hidden=true;
            versos.textContent='';
            $('#b-leitura footer').textContent='';
            if(igreja) return;
            referencia();
            $('#b-indice').hidden=integrado;
            if(integrado) {
                status.textContent='Carregando capítulo…';
                const id=pedido;
                espera=setTimeout(()=>carregar(id,dados),180);
            } else {
                status.textContent='Leitura online pelo YouVersion';
                indice();
            }
        }
        function passo(delta) {
            numero+=delta;
            if(numero<1) numero=livros[--pos][2];
            else if(numero>livros[pos][2]) {pos++;numero=1;}
            atualizar();
        }
        function montar() {
            let grupo;
            livros.forEach(([codigo,nome],i)=>{
                if(i===0 || i===39) {
                    grupo=document.createElement('optgroup');
                    grupo.label=i===0?'Antigo Testamento':'Novo Testamento';
                    livro.appendChild(grupo);
                }
                grupo.appendChild(new Option(nome,codigo));
            });
            botoes.forEach(b=>b.onclick=()=>{atual=b.dataset.versao;atualizar();});
            livro.onchange=()=>{pos=livro.selectedIndex;numero=1;atualizar();};
            cap.onchange=()=>{numero=Number(cap.value);atualizar();};
            $('#b-atualizar').onclick=()=>atualizar();
            $('#b-anterior').onclick=()=>passo(-1);
            $('#b-proximo').onclick=()=>passo(1);
            montado=true;
        }
        return {
            receber(marca) {
                // Uma mudança no outro aparelho vale na próxima abertura, sem interromper quem lê.
                if(!marca) return;
                const [versao,codigo,n]=marca.slice(2).split(':');
                const i=livros.findIndex(l=>l[0]===codigo);
                if(i>=0 && Number(n)>0 && Number(n)<=livros[i][2] && botoes.some(b=>b.dataset.versao===versao))
                    pendente={versao,pos:i,numero:Number(n)};
            },
            tela(id) {
                if(id!=='biblia') return cancelar();
                if(!montado) montar();
                if(pendente) {
                    atual=pendente.versao;pos=pendente.pos;numero=pendente.numero;
                    pendente=null;
                }
                atualizar(true,false);
            },
            encerrar:cancelar
        };
    }
    return {iniciar};
})();
