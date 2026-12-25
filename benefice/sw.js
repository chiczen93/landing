// Zena Bénéfice – service worker : installable, ouverture rapide. Les données (webhook n8n) ne sont jamais mises en cache.
const CACHE = 'zena-benefice-v2';
self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', e => e.waitUntil((async () => {
  for (const k of await caches.keys()) if (k !== CACHE) await caches.delete(k);
  await self.clients.claim();
})()));
self.addEventListener('fetch', e => {
  const req = e.request, url = new URL(req.url);
  if (req.method !== 'GET' || url.origin !== self.location.origin) return;
  if (url.pathname.endsWith('/version.txt') || url.pathname.endsWith('/sw.js')) return;
  const asset = /\/icons\//.test(url.pathname) || /\.(webmanifest|png)$/.test(url.pathname);
  if (req.mode !== 'navigate' && !asset) return;
  e.respondWith((async () => {
    const cache = await caches.open(CACHE);
    if (req.mode === 'navigate') {            // la page : réseau d'abord (toujours la dernière version), cache si hors ligne
      try { const r = await fetch(req, { cache: 'no-store' }); if (r && r.ok) cache.put(req, r.clone()); return r; } catch (x) { return (await cache.match(req)) || Response.error(); }
    }
    const cached = await cache.match(req);
    const maj = fetch(req).then(r => { if (r && r.ok) cache.put(req, r.clone()); return r; }).catch(() => null);
    if (cached) { e.waitUntil(maj); return cached; }
    return (await maj) || Response.error();
  })());
});
