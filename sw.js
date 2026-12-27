// Guarda o app no aparelho. Abre SEMPRE pela copia guardada; a internet so serve para atualizar.
// Servidor fora do ar, dominio vencido, erro 403/500 ou sem sinal: o app continua abrindo igual.
var CACHE = 'letras-v3';
var FILES = ['./', 'index.html', 'manifest.webmanifest', 'icon-192.png', 'icon-512.png', 'apple-touch-icon.png'];

self.addEventListener('install', function(e){
  e.waitUntil(caches.open(CACHE).then(function(c){
    return c.addAll(FILES.map(function(f){ return new Request(f, {cache:'reload'}); }));
  }).then(function(){ return self.skipWaiting(); }));
});

self.addEventListener('activate', function(e){
  e.waitUntil(
    caches.keys().then(function(keys){
      return Promise.all(keys.filter(function(k){ return k !== CACHE; }).map(function(k){ return caches.delete(k); }));
    }).then(function(){ return self.clients.claim(); })
  );
});

// So grava resposta boa do proprio site. Pagina de erro nunca substitui a copia guardada.
function atualiza(url){
  return fetch(url, {cache:'no-cache'}).then(function(res){
    if(!res.ok || res.redirected || res.type !== 'basic') return;
    return caches.open(CACHE).then(function(c){ return c.put(url, res); });
  }).catch(function(){});
}

self.addEventListener('fetch', function(e){
  if(e.request.method !== 'GET') return;
  var url = new URL(e.request.url);
  if(url.origin !== location.origin || /\.apk$/.test(url.pathname)) return;
  url.search = ''; url.hash = '';
  var pagina = e.request.mode === 'navigate';
  e.respondWith(caches.open(CACHE).then(function(c){
    return c.match(url.href).then(function(guardado){
      if(guardado){ e.waitUntil(atualiza(url.href)); return guardado; }
      return fetch(e.request).then(function(res){
        if(res.ok || !pagina) return res;
        return c.match('index.html').then(function(r){ return r || res; });
      }, function(err){
        if(!pagina) throw err;
        return c.match('index.html').then(function(r){ if(r) return r; throw err; });
      });
    });
  }));
});
