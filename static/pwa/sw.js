const CACHE_NAME = 'deux-static-v1'
const PRECACHE_URLS = [
  '/offline',
  '/static/brand-mark.svg',
  '/static/pwa/icon-192.png',
  '/static/pwa/icon-512.png',
  '/static/pwa/icon-maskable-512.png',
]

self.addEventListener('install', (event) => {
  event.waitUntil(caches.open(CACHE_NAME).then((cache) => cache.addAll(PRECACHE_URLS)))
  self.skipWaiting()
})

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) => Promise.all(
      keys.filter((key) => key !== CACHE_NAME).map((key) => caches.delete(key)),
    )),
  )
  self.clients.claim()
})

function isCacheableStaticAsset(url) {
  if (url.origin !== self.location.origin) return false
  if (PRECACHE_URLS.includes(url.pathname)) return true
  return /^\/static\/vue\/assets\/.+-[A-Za-z0-9_-]{8,}\.(?:css|js)$/.test(url.pathname)
}

self.addEventListener('fetch', (event) => {
  if (event.request.method !== 'GET') return

  const url = new URL(event.request.url)
  if (event.request.mode === 'navigate') {
    event.respondWith(fetch(event.request).catch(() => caches.match('/offline')))
    return
  }

  if (!isCacheableStaticAsset(url)) return
  event.respondWith(
    caches.match(event.request).then((cached) => cached || fetch(event.request).then((response) => {
      if (response.ok) {
        const copy = response.clone()
        caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy))
      }
      return response
    })),
  )
})
