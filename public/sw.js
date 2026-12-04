/* sw.js — Turnos · Calendario Laboral: funciona sin conexión una vez abierta. */
const CACHE = 'turnos-cache-v3';
const CORE = ['./', './index.html', './manifest.webmanifest', './icon-192.png', './icon-512.png'];
const CDN = /^https:\/\/(esm\.sh|aistudiocdn\.com|fonts\.googleapis\.com|fonts\.gstatic\.com)\//;

self.addEventListener('install', e => {
  self.skipWaiting();
  e.waitUntil(caches.open(CACHE).then(c => Promise.all(CORE.map(u => c.add(u).catch(() => {})))));
});

self.addEventListener('activate', e => {
  e.waitUntil(
    caches.keys()
      .then(ks => Promise.all(ks.filter(k => k !== CACHE).map(k => caches.delete(k))))
      .then(() => self.clients.claim()),
  );
});

/* Responde al instante desde la caché y la actualiza en segundo plano. */
self.addEventListener('fetch', e => {
  const req = e.request;
  if (req.method !== 'GET') return;
  const same = req.url.startsWith(self.location.origin);
  if (!same && !CDN.test(req.url)) return;
  e.respondWith(
    caches.open(CACHE).then(async c => {
      const hit = await c.match(req, { ignoreSearch: same });
      const net = fetch(req)
        .then(r => { if (r && (r.ok || r.type === 'opaque')) c.put(req, r.clone()); return r; })
        .catch(async () => hit || (req.mode === 'navigate' ? (await c.match('./index.html')) || c.match('./') : Response.error()));
      return hit || net;
    }),
  );
});
