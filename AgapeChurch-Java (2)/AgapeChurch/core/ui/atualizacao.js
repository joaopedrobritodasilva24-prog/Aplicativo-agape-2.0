// Só a interface hospedada recebe atualizações. Uma publicação não muda a versão do aplicativo.
const Atualizacao=(()=>{
    'use strict';
    const $=id=>document.getElementById(id);
    const atual=document.querySelector('main').dataset.versaoApp;
    const estado=$('rede-estado');
    let aviso;
    function informar(texto,tempo=4000) {
        clearTimeout(aviso);
        estado.textContent=texto;
        estado.hidden=!texto;
        if(tempo) aviso=setTimeout(()=>estado.hidden=true,tempo);
    }
    if(!Acesso.remoto || !atual) return {verificar(){},informar};
    const caixa=$('nova-versao'), linha=caixa.querySelector('p'), instalar=$('aplicar-versao');
    const formato=/^[a-f0-9]{24}$/;
    let nova='', adiada='', ate=0, pedindo=false, desligado=false, confirmarAte=0;
    function conexao(ok) {
        if(!ok && !desligado) informar('Sem conexão. Tentando reconectar…',0);
        if(ok && desligado) informar('Conexão restabelecida.');
        desligado=!ok;
    }
    function verificar(id) {
        if(!formato.test(id)) return;
        conexao(true);
        if(id===atual || (id===adiada && Date.now()<ate)) return;
        if(nova!==id||caixa.hidden) {
            nova=id;
            confirmarAte=0;
            instalar.textContent='Atualizar agora';
            linha.textContent='Uma nova versão do Ágape Church está pronta.';
            caixa.hidden=false;
        }
    }
    async function consultar() {
        const controle=new AbortController();
        const espera=setTimeout(()=>controle.abort(),6000);
        try {
            const r=await fetch('/versao',{cache:'no-store',credentials:'omit',mode:'same-origin',signal:controle.signal});
            if(!r.ok) throw Error();
            const v=(await r.json()).versao;
            if(!formato.test(v)) throw Error();
            return v;
        } finally {clearTimeout(espera);}
    }
    async function conferir() {
        if(document.hidden||pedindo||instalar.disabled) return;
        pedindo=true;
        try {
            const id=await consultar();
            if(id===atual) caixa.hidden=true;
            verificar(id);
        } catch(e) {conexao(false);}
        finally {pedindo=false;}
    }
    $('adiar-versao').onclick=()=>{
        adiada=nova;ate=Date.now()+30*60*1000;
        caixa.hidden=true;
    };
    instalar.onclick=async()=>{
        if(Acesso.gravando()) {linha.textContent='Aguarde o envio em andamento antes de atualizar.';return;}
        const editando=Array.from(document.querySelectorAll('main input,main textarea,main select')).some(n=>
            !n.disabled && (n.type==='checkbox'?n.checked!==n.defaultChecked:
            n.tagName==='SELECT'?n.form&&n.selectedIndex>0:n.value!==n.defaultValue && n.value!==''));
        const alerta=[editando?'Alterações que ainda não foram enviadas serão perdidas.':'',
            Acesso.temporaria()?'Você vai precisar entrar novamente porque não marcou “Manter conectado”.':''].filter(Boolean);
        if(alerta.length && Date.now()>confirmarAte) {
            confirmarAte=Date.now()+30000;
            linha.textContent=alerta.join(' ');
            instalar.textContent='Confirmar';
            return;
        }
        confirmarAte=0;
        instalar.textContent='Atualizar agora';
        instalar.disabled=true;
        linha.textContent='Verificando a atualização…';
        try {
            const id=await consultar();
            if(id===atual) {caixa.hidden=true;return;}
            if(Acesso.gravando()) {linha.textContent='Aguarde a conclusão do envio.';return;}
            location.reload();
        } catch(e) {linha.textContent='Não foi possível atualizar. Confira sua conexão e tente novamente.';}
        finally {instalar.disabled=false;}
    };
    if('serviceWorker' in navigator && window.isSecureContext)
        navigator.serviceWorker.register('/sw.js',{scope:'/',updateViaCache:'none'}).catch(()=>{});
    window.addEventListener('online',conferir);
    window.addEventListener('offline',()=>conexao(false));
    window.addEventListener('pageshow',conferir);
    document.addEventListener('visibilitychange',conferir);
    setInterval(conferir,30000);
    return {verificar,informar};
})();
