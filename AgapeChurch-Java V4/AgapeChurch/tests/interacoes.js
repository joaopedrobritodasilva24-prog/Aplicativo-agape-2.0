(function(){
 const $=s=>document.querySelector(s),all=s=>Array.from(document.querySelectorAll(s)), click=s=>$(s).click();
 let passed=0;
 function ok(cond,t){if(!cond) throw Error(t);passed++}
 function tela(id){
    ok(document.querySelectorAll('section:not([hidden])').length===1 && !$('#'+id).hidden,id);
    ok($('#'+id).scrollWidth<=$('#'+id).clientWidth+1,id+' overflow '+$('#'+id).scrollWidth);
    ok($('#'+id).clientHeight===innerHeight,id+' height '+$('#'+id).clientHeight);
 }
 const nav=n=>click('[data-nav="'+n+'"]');
 const menu=n=>click('#mais [data-go="'+n+'"]');
 const voltar=()=>window.voltar();
 const valor=t=>{const i=$('#pesquisa input');i.value=t;i.dispatchEvent(new Event('input'))};
 try{
 tela('home');
 ok(!$('nav').hidden && all('nav button').length===5,'nav');
 click('#home details summary');ok($('#home details').open,'expandir');click('.chamada');tela('agenda');
 click('[data-favorito="uncao"]');ok($('[data-favorito="uncao"]').getAttribute('aria-pressed')==='true','favorito');
 click('#agenda [data-busca]');tela('pesquisa');valor('uncao');ok(all('.resultados .evento').length===1,'buscar');voltar();tela('agenda');voltar();tela('home');
 click('.sino');tela('notificacoes');ok($('nav').hidden,'nav oculto');
 for(let i=0;i<2;i++){
   click('[data-aviso="'+i+'"]');ok(!$('#aviso'+i).hidden,'modal');click('#aviso'+i+' [data-fechar]');ok($('#aviso'+i).hidden,'fechar');
 }
 click('#notificacoes [data-aba="1"]');ok(all('#notificacoes [data-aviso]:not([hidden])').length===2,'lidas');
 click('#notificacoes [data-aba="0"]');click('[data-ler-todos]');ok(all('#notificacoes [data-aviso]:not([hidden])').length===0,'todas lidas');voltar();tela('home');
 nav('palavras');tela('palavras');click('#palavras [data-busca]');valor('fe ensinada');ok(all('.resultados .video').length===1,'video repetido');voltar();
 nav('contribua');tela('contribua');click('[data-go=contribuicoes]');tela('contribuicoes');click('#contribuicoes [data-aba="1"]');ok($('#contribuicoes .painel').hidden,'recorrente');voltar();
 nav('mais');tela('mais');menu('perfil');tela('perfil');all('.grupo summary').forEach(s=>s.click());ok(all('.grupo details[open]').length===5,'campos');voltar();
 menu('trilhas');tela('trilhas');for(const c of ['Tadel','Espresso','EDD']){click('[data-curso='+c+']');tela('aula');ok($('#titulo-curso').textContent===c,'curso');voltar();}voltar();
 for(let id of ['aovivo','downloads','paginas','leituras','contato','oracao','biblia','testemunhos']){menu(id);tela(id);voltar();}
 menu('biblia');click('[data-fonte="1"]');ok($('.texto').style.fontSize==='19px','tamanho');click('[data-noite]');ok($('#biblia').classList.contains('noite'),'noite');voltar();
 menu('testemunhos');click('[data-filtrar="Outros"]');ok(all('#testemunhos .relato:not([hidden])').length===3,'filtrar');click('#testemunhos [data-celebrar="0"]');ok($('#home [data-conta="0"]').textContent==='116','celebrar');voltar();
 menu('oracao');click('#oracao input');ok($('#oracao input').checked,'contato');ok($('#oracao .principal').disabled,'envio');voltar();
 ok(all('img[src],script[src],iframe').length===0,'externos');
 console.log('OK '+passed+' verificações com '+innerWidth+' x '+innerHeight);
 }catch(e){console.error('FALHA '+e.message+' '+e.stack)}
})();
