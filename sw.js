/* Fei Fei Sibuk — service worker.
   Selalu ambil versi terbaru dari internet; salinan tersimpan hanya dipakai saat offline. */
const C = 'ffs-v1';
const CORE = ['./', './icons/icon-192.png', './icons/icon-180.png', './vendor/jsqr.min.js', './manifest.webmanifest'];

self.addEventListener('install', e => {
  self.skipWaiting();
  e.waitUntil(caches.open(C).then(c => c.addAll(CORE)).catch(() => {}));
});

self.addEventListener('activate', e => {
  e.waitUntil((async () => {
    for (const k of await caches.keys()) if (k !== C) await caches.delete(k);
    await self.clients.claim();
  })());
});

self.addEventListener('fetch', e => {
  const r = e.request;
  if (r.method !== 'GET') return;
  const u = new URL(r.url);
  if (u.origin !== location.origin) return;
  const nav = r.mode === 'navigate';
  const key = nav ? './' : r;
  e.respondWith((async () => {
    try {
      const res = nav ? await fetch(u.pathname + u.search, { cache: 'no-store', credentials: 'same-origin' }) : await fetch(r);
      if (res && res.ok && (nav || /\.(png|js|webmanifest)$/.test(u.pathname))) {
        const c = await caches.open(C);
        c.put(key, res.clone()).catch(() => {});
      }
      return res;
    } catch (err) {
      const c = await caches.open(C);
      return (await c.match(key)) || (nav && await c.match('./')) || Response.error();
    }
  })());
});
