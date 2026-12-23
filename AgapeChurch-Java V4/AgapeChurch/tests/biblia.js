// Execute no console da prévia local com uma conta de teste, depois de entrar.
// Os links são conferidos sem abrir janelas nem baixar os capítulos.
(function(){
    'use strict';
    const $=s=>document.querySelector(s);
    if(document.querySelector('main').dataset.acesso!=='local') throw Error('Teste apenas na prévia local.');
    const testar=(ok,msg)=>{if(!ok) throw new Error(msg);};
    const clicar=s=>$(s).click();
    clicar('[data-nav="mais"]');clicar('#mais [data-go="biblia"]');
    const livro=$('#b-livro'),cap=$('#b-capitulo'),link=$('#b-ler'),grade=$('.b-grade');
    const inicial=[$('#biblia [data-versao][aria-pressed="true"]').dataset.versao,livro.value,cap.value];
    const mudar=(campo,valor)=>{campo.value=String(valor);campo.dispatchEvent(new Event('change'));};
    const versao=v=>clicar('[data-versao="'+v+'"]');
    testar(livro.options.length===66 && livro.lastChild.children.length===27,'Testamentos');
    let total=0;
    for(const [v,id] of [['NVT',1930],['NVI',129]]) {
        versao(v);
        let quant=0;
        for(const opcao of Array.from(livro.options)) {
            mudar(livro,opcao.value);
            testar(grade.children.length===cap.length && cap.length>0,opcao.text);
            for(let n=1;n<=cap.length;n++) {
                mudar(cap,n);
                const url='https://www.bible.com/pt/bible/'+id+'/'+opcao.value+'.'+n+'.'+v;
                const a=grade.children[n-1];
                testar(link.href===url && a.href===url && a.getAttribute('aria-current')==='true',url);
                quant++;
            }
        }
        testar(quant===1189 && $('#b-proximo').disabled && livro.value==='REV' && cap.value==='22',v+' final');
        total+=quant;
        mudar(livro,'GEN');testar($('#b-anterior').disabled,v+' início');
        mudar(livro,'PSA');mudar(cap,150);clicar('#b-proximo');
        testar(livro.value==='PRO'&&cap.value==='1','Próximo livro');
        clicar('#b-anterior');testar(livro.value==='PSA'&&cap.value==='150','Livro anterior');
        mudar(livro,'JHN');mudar(cap,3);versao(v==='NVT'?'NVI':'NVT');
        testar(livro.value==='JHN'&&cap.value==='3','Troca de tradução');
    }
    versao('igreja');
    testar(!$('#b-igreja').hidden && $('#b-online').hidden,'Leituras da igreja');
    versao('NVT');mudar(livro,inicial[1]);mudar(cap,inicial[2]);versao(inicial[0]);
    testar($('#biblia').scrollWidth<=$('#biblia').clientWidth+1,'Largura da tela');
    window.voltar();
    console.log('Bíblia OK · '+total+' referências verificadas');
})();
