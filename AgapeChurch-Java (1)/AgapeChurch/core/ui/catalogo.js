if (!Element.prototype.replaceChildren) {
    Object.defineProperty(Element.prototype,"replaceChildren",{configurable:true,writable:true,value:function(...itens){this.textContent="";this.append(...itens);}});
}
// As publicações usam as mesmas áreas e modelos do aplicativo instalado.
const Catalogo=(function(){
    'use strict';
    const areas={
        noticias:'Fique por dentro', agenda:'Agenda', trilhas:'Trilhas', palavras:'Palavras',
        avisos:'Notificações', aovivo:'Ao vivo', testemunhos:'Testemunhos', projetos:'Contribua',
        leituras:'Leituras', paginas:'Nossas páginas', downloads:'Downloads', grupos:'Grupos',
        biblia:'Bíblia', capa:'Capa da agenda', tv:'Capa de Ao vivo', assinaturas:'Assinaturas'
    };
    const br='America/Sao_Paulo';
    const dataHora=ms=>new Date(Number(ms)).toLocaleString('pt-BR',{timeZone:br,day:'2-digit',month:'2-digit',year:'numeric',hour:'2-digit',minute:'2-digit'});
    const data=p=>(p.data?p.data.split('-').reverse().join('/'):'')+(p.hora?' às '+p.hora:'');
    const $=(q,no=document)=>no.querySelector(q), todos=(q,no=document)=>Array.from(no.querySelectorAll(q));
    function el(tag,classe,conteudo) {
        const e=document.createElement(tag);
        if(classe) e.className=classe;
        if(conteudo!==undefined) e.textContent=conteudo;
        if(tag==='button') e.type='button';
        return e;
    }
    function web(s) {
        try {const u=new URL(s);return u.protocol==='https:'&&!u.username&&!u.password;} catch(e){return false;}
    }
    function iniciar(ui) {
        const origem={}, imagens=new Map(), modelos={}, tudo=new Map();
        const fotos=todos('.arte');
        const arquivo=no=>no&&Array.from(no.classList).find(c=>c.startsWith('im-'))||'';
        for(const foto of fotos) if(arquivo(foto)) imagens.set(arquivo(foto),foto.cloneNode(true));
        function arte(p) {
            const foto=p.imagem;
            if(imagens.has(foto)) {
                const a=imagens.get(foto).cloneNode(true);
                a.setAttribute('aria-label',p.titulo);
                return a;
            }
            const a=el('div','arte a-foto');
            if(foto && (web(foto)||/^data:image\/(png|webp|jpeg);base64,/.test(foto))) {
                const i=el('img');i.alt=p.titulo;i.referrerPolicy='no-referrer';i.src=foto;
                a.append(i);
            } else {
                const b=el('span','a-marca');
                b.append(el('i','arte im-logo'),el('b','',p.titulo));a.append(b);
            }
            return a;
        }
        const home=$('#home .bloco:nth-child(2) .miolo'), novidades=$('#home .bloco:nth-child(3) .dupla');
        const temas=todos('[data-filtrar]').map(n=>n.dataset.filtrar);
        function registrar(area,no,indice,dados) {
            const id=area+'-'+indice;
            origem[id]=Object.assign({id,area,titulo:no.dataset.termo||'',imagem:arquivo(no.matches('.arte')?no:$('.arte',no))},dados);
            no.dataset.publicacao=id;
            if(!modelos[area]) modelos[area]=no.cloneNode(true);
        }
        const comQuebras=n=>Array.from(n.childNodes).map(x=>x.nodeName==='BR'?'\n':x.textContent).join('').trim();
        todos('article',novidades).forEach((n,i)=>registrar('noticias',n,i,{titulo:$('.nome',n).textContent}));
        todos('#agenda .evento').forEach((n,i)=>{
            const dia=$('time',n).textContent;
            registrar('agenda',n,i,{data:dia?'2026-'+dia.slice(3,5)+'-'+dia.slice(0,2):'',hora:dia.slice(-5),inscricao:$('.tag',n)?'1':''});
        });
        todos('#trilhas [data-curso]').forEach((n,i)=>registrar('trilhas',n,i,{titulo:n.dataset.curso,link:n.dataset.video}));
        const titulos=[];
        todos('#palavras .video').forEach(n=>{
            if(titulos.includes(n.dataset.termo)) {n.dataset.publicacao='palavras-'+titulos.indexOf(n.dataset.termo);return;}
            const i=titulos.push(n.dataset.termo)-1;
            const destaque=todos('.video',home)[i];
            registrar('palavras',n,i,{autor:destaque?$('.sub',destaque).textContent:'',texto:$('.sub',n).textContent,destaque:destaque?'1':''});
            if(destaque) destaque.dataset.publicacao='palavras-'+i;
        });
        todos('#notificacoes [data-aviso]').forEach((n,i)=>{
            const modal=$('#aviso'+i), txt=modal?$('.dialogo h1 + div',modal):$('div',n);
            registrar('avisos',n,i,{texto:comQuebras(txt),imagem:modal?arquivo($('.arte',modal)):'',original:$('time',n).textContent});
        });
        todos('#testemunhos .relato').forEach((n,i)=>{
            registrar('testemunhos',n,i,{titulo:$('.autor',n).textContent.trim(),tema:n.dataset.tema,texto:$('p',n).firstChild.textContent.trim(),total:$('[data-base]',n).dataset.base});
            todos('.relato',home)[i].dataset.publicacao='testemunhos-'+i;
        });
        todos('#contribua .projeto').forEach((n,i)=>registrar('projetos',n,i,{}));
        registrar('capa',$('#agenda .im-teologia'),0,{titulo:'Curso livre de Teologia'});
        registrar('tv',$('#aovivo > .arte'),0,{titulo:'Ágape Church TV'});
        const capitulo=$('#biblia .texto');
        registrar('biblia',capitulo,0,{titulo:'Gênesis 1',texto:todos('p',capitulo).map(p=>p.textContent).join('\n')});
        const lista=area=>Array.from(tudo.values()).filter(r=>r.area===area && r.removido!=='1')
            .sort((a,b)=>Number(b.quando||0)-Number(a.quando||0));
        const visiveis=area=>lista(area).filter(p=>p.oculto!=='1');
        function acionar(no,p) {
            no.dataset.publicacao=p.id;
            no.dataset.termo=p.titulo;
            no.classList.add('a-toque');
            if(no.tagName!=='BUTTON') {no.tabIndex=0;no.setAttribute('role','button');}
            return no;
        }
        function geral(p) {
            const n=el('button','cartao a-material');
            if(p.imagem) n.append(arte(p));
            const bloco=el('div');
            bloco.append(el('strong','',p.titulo));
            if(p.data||p.hora) bloco.append(el('time','',data(p)));
            if(p.texto) bloco.append(el('p','',p.texto.slice(0,140)));
            n.append(bloco);return acionar(n,p);
        }
        function relato(p) {
            const n=modelos.testemunhos.cloneNode(true);
            n.dataset.tema=p.tema||'Outros';
            $('.autor',n).lastChild.textContent=p.titulo;
            $('.assunto',n).textContent=n.dataset.tema;
            $('p',n).firstChild.textContent=(p.texto||'').slice(0,156)+((p.texto||'').length>156?'… ':' ');
            $('p button',n).disabled=false;
            const numero=p.id.split('-')[1];
            const original=$('#testemunhos [data-celebrar="'+numero+'"]');
            const ativo=!!original&&original.getAttribute('aria-pressed')==='true';
            const b=$('[data-celebrar]',n);
            b.dataset.celebrar=numero;b.setAttribute('aria-pressed',String(ativo));
            const c=$('[data-conta]',n);
            c.dataset.conta=numero;c.dataset.base=origem[p.id]?origem[p.id].total:'0';
            c.textContent=Number(c.dataset.base)+(ativo?1:0);
            return acionar(n,p);
        }
        function video(p,naHome) {
            const n=el('article','video');
            const f=arte(p);
            if(!naHome) {
                const play=el('div','play');
                play.append(f,$('.i-triangulo',modelos.palavras).cloneNode(true));n.append(play);
            } else n.append(f);
            n.append(el('div','nome',p.titulo),el('div','sub',(naHome?p.autor:p.texto)||''));
            return acionar(n,p);
        }
        function evento(p) {
            const n=modelos.agenda.cloneNode(true);
            $('.arte',n).replaceWith(arte(p));
            $('.info .linha span',n).textContent=p.titulo;
            const base=$('#agenda [data-publicacao="'+p.id+'"] .fav');
            const fav=$('.fav',n);
            fav.dataset.favorito=base?base.dataset.favorito:p.id;
            fav.setAttribute('aria-pressed',base?base.getAttribute('aria-pressed'):'false');
            if(p.inscricao!=='1') $('.tag',n).remove();
            $('time',n).textContent=data(p);
            return acionar(n,p);
        }
        function mostrar(area) {
            let ps=visiveis(area);
            if(area==='noticias') {
                novidades.replaceChildren(...ps.map(p=>{
                    const n=el('article');n.append(arte(p),el('div','nome',p.titulo));return acionar(n,p);
                }));
                novidades.nextElementSibling.hidden=ps.length<=4;
                return;
            }
            if(area==='agenda') {
                const hoje=new Date().toLocaleDateString('sv-SE',{timeZone:br});
                const chave=p=>!p.data?'1':(p.data<hoje?'2':'0')+p.data+(p.hora||'');
                const cards=ps.sort((a,b)=>chave(a).localeCompare(chave(b))).map(evento);
                todos('#agenda .evento, #agenda .a-vazio').forEach(n=>n.remove());
                $('#agenda .pad').append(...cards);
                if(!cards.length) $('#agenda .pad').append(el('p','a-vazio','Nenhum evento cadastrado.'));
                const chamada=$('#home .chamada span');
                chamada.textContent=ps.length?ps[0].titulo:'Nenhum evento cadastrado.';
                if(ps.length) chamada.append(el('br'),el('b','',data(ps[0])));
                return;
            }
            if(area==='trilhas') {
                todos('#trilhas .trilha,#trilhas .a-vazio').forEach(n=>n.remove());
                for(const p of ps) {
                    const n=modelos.trilhas.cloneNode(true);
                    $('b',n).textContent=p.titulo;n.dataset.curso=p.titulo;n.dataset.video=p.link||'';
                    if(p.imagem) $('.semimg',n).replaceWith(arte(p));
                    $('#trilhas .pad').append(acionar(n,p));
                }
                if(!ps.length) $('#trilhas .pad').append(el('p','a-vazio','Nenhuma trilha disponível.'));
                return;
            }
            if(area==='palavras') {
                const dest=ps.filter(p=>p.destaque==='1');
                const faixas=[dest,ps,ps.filter(p=>p.destaque!=='1'),ps];
                todos('#palavras .faixa').forEach((n,i)=>{
                    $('.carrossel',n).replaceChildren(...faixas[i].map(p=>video(p,false)));n.hidden=!faixas[i].length;
                });
                todos(':scope > .video',home).forEach(n=>n.remove());
                const dupla=$('.dupla',home);
                if(dest[0]) dupla.before(video(dest[0],true));
                dupla.replaceChildren(...dest.slice(1,3).map(p=>video(p,true)));
                return;
            }
            if(area==='testemunhos') {
                const cards=ps.map(relato), filtro=$('[data-filtrar][aria-pressed=true]');
                todos('.relato',home).forEach(n=>n.remove());
                home.lastElementChild.before(...cards.slice(0,3).map(n=>n.cloneNode(true)));
                if(filtro) cards.forEach(n=>n.hidden=n.dataset.tema!==filtro.dataset.filtrar);
                $('#testemunhos .pad').replaceChildren(...cards);return;
            }
            if(area==='projetos') {
                $('#contribua .dupla').replaceChildren(...ps.map(p=>{
                    const n=modelos.projetos.cloneNode(true);
                    $('.arte',n).replaceWith(arte(p));$('.nome',n).textContent=p.titulo;
                    $('.principal',n).disabled=false;return acionar(n,p);
                }));return;
            }
            if(area==='avisos') {
                const mural=$('#notificacoes .avisos');
                todos('[data-aviso]',mural).forEach(n=>n.remove());
                for(const p of ps) {
                    const n=el('button','cartao aviso');
                    n.dataset.aviso=p.quando?p.id+'-'+p.quando:p.id.split('-')[1];
                    n.append(el('strong','',p.titulo),el('div','',(p.texto||"").slice(0,150)),el('time','',p.quando?dataHora(p.quando):p.original));
                    mural.append(acionar(n,p));
                }
                ui.atualizarAvisos();return;
            }
            if(area==='capa'||area==='tv') {
                const antiga=$(area==='capa'?'#agenda .pad > .arte':'#aovivo > .arte');
                if(ps.length) antiga.replaceWith(acionar(arte(ps[0]),ps[0]));
                else antiga.hidden=true;
                if(area==='capa') $('#agenda .pontos').hidden=!ps.length;
                return;
            }
            if(area==='biblia') {
                const titulo=$('#biblia .capitulo');
                const escolha=el('select');escolha.setAttribute('aria-label','Leitura bíblica');
                for(const p of ps) escolha.add(new Option(p.titulo,p.id));
                escolha.onchange=()=>{capitulo.replaceChildren(...(ps.length?(tudo.get(escolha.value).texto||'').split('\n'):[]).map(t=>el('p','',t)));};
                escolha.onchange();titulo.replaceChildren(escolha);titulo.hidden=!ps.length;return;
            }
            if(area==='assinaturas') {
                const b=$('#a-assinaturas');b.disabled=!ps.length;b.dataset.go=area;
            }
            if(area==='grupos') {
                let menu=$('#a-grupos');
                if(!menu) {
                    menu=$('#a-assinaturas').cloneNode(true);menu.id='a-grupos';$('span',menu).textContent='Grupos';
                    menu.disabled=false;menu.dataset.go='grupos';
                    menu.onclick=()=>setTimeout(()=>$('#grupos [data-aba="1"]').click(),0);
                    $('#a-assinaturas').before(menu);
                }
                menu.hidden=!ps.length;
            }
            const alvo=$('#'+area);
            if(!alvo)return;
            let box=$('.a-conteudo',alvo);
            if(!box) {box=el('div','pad a-conteudo');alvo.append(box);}
            if(area==='grupos') {box.dataset.painel='1';box.hidden=$('[data-aba="1"]',alvo).getAttribute('aria-selected')!=='true';}
            box.replaceChildren(...ps.map(geral));
            const vazio=$('.vazio',alvo);if(vazio) vazio.hidden=!!ps.length;
            box.hidden=box.hidden&&area==='grupos';
        }
        let anterior={};
        function aplicar(posts) {
            const proximos={}, areasNovas=new Set();
            tudo.clear();Object.values(origem).forEach(p=>tudo.set(p.id,p));
            for(const p of posts) {
                if(!Object.hasOwnProperty.call(areas,p.area)||!new RegExp('^'+p.area+'-[a-z0-9]+$').test(p.id)) continue;
                tudo.set(p.id,p);proximos[p.id]=p;
                if(!anterior[p.id]||anterior[p.id].quando!==p.quando) areasNovas.add(p.area);
            }
            for(const p of Object.values(anterior)) if(!proximos[p.id]) areasNovas.add(p.area);
            const aberta=$('.a-modal[data-item]');
            if(aberta) {
                const id=aberta.dataset.item;
                if((anterior[id]||{}).quando!==(proximos[id]||{}).quando) ui.fechar();
            }
            anterior=proximos;
            for(const area of areasNovas) mostrar(area);
            if(areasNovas.size) ui.buscar();
        }
        function clicar(e) {
            const n=e.target.closest('[data-publicacao]');
            if(!n||e.target.closest('[data-celebrar],[data-favorito],[data-curso],.compartilhar'))return false;
            const p=tudo.get(n.dataset.publicacao);
            if(!p || p.area==='biblia'||(p.area==='avisos'&&!p.quando)) return false;
            if(p.area==='avisos') ui.ler(n.dataset.aviso);
            if(p.link && ['palavras','aovivo','tv'].includes(p.area)) {
                ui.abrirCurso({dataset:{curso:p.titulo,video:p.link}});return true;
            }
            const modal=el('div','fundo a-modal'), cartao=el('article','dialogo');
            modal.dataset.item=p.id;
            modal.setAttribute('role','dialog');modal.setAttribute('aria-modal','true');
            modal.append(cartao);
            if(p.imagem) cartao.append(arte(p));
            cartao.append(el('h1','',p.titulo));
            if(p.data||p.hora) cartao.append(el('strong','',data(p)));
            if(p.local||p.autor) cartao.append(el('p','',p.local||p.autor));
            if(p.texto) cartao.append(el('p','a-texto',p.texto));
            if(p.link && web(p.link)) {
                const a=el('a','principal',({downloads:'Baixar material',agenda:'Abrir inscrição',projetos:'Colabore'})[p.area]||'Abrir link');
                a.href=p.link;a.target='_blank';a.rel='noopener noreferrer';cartao.append(a);
            }
            const fechar=el('button','principal','Ok');fechar.dataset.fechar='';cartao.append(fechar);
            ui.exibirDialogo(modal);return true;
        }
        return {aplicar,lista,temas,arte,clicar};
    }
    return {iniciar,dataHora,areas,web,el};
})();

