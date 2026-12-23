// Só navegações. Não guardar credenciais, páginas, textos nem respostas da API.
self.addEventListener('install',e=>e.waitUntil(self.skipWaiting()));
self.addEventListener('activate',e=>e.waitUntil(self.clients.claim()));
self.addEventListener('fetch',e=>{
    if(e.request.mode!=='navigate'||new URL(e.request.url).origin!==self.location.origin) return;
    e.respondWith(fetch(e.request).catch(()=>new Response(
        '<!doctype html><html lang="pt-BR"><meta charset=utf-8><meta name="viewport" content="width=device-width,initial-scale=1">'+
        '<title>Ágape Church</title><body style="font:16px system-ui;color:#161d2c;padding:12vh 6vw;text-align:center">'+
        '<h2>Ágape Church</h2><p>Você está sem conexão. Verifique sua internet.</p>'+
        '<a style="display:inline-block;background:#161d2c;color:white;padding:14px 24px;border-radius:7px;text-decoration:none" href="/">Tentar novamente</a></body></html>',
        {headers:{'Content-Type':'text/html; charset=utf-8','Cache-Control':'no-store'}})));
});
