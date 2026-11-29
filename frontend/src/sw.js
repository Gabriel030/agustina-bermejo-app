import { precacheAndRoute, cleanupOutdatedCaches, matchPrecache } from 'workbox-precaching'
import { NavigationRoute, registerRoute } from 'workbox-routing'
import { CacheFirst, NetworkFirst } from 'workbox-strategies'
import { ExpirationPlugin } from 'workbox-expiration'
import { CacheableResponsePlugin } from 'workbox-cacheable-response'
import {
  NAVIGATION_CACHE,
  NAVIGATION_DENYLIST,
  NAVIGATION_NETWORK_TIMEOUT_SECONDS,
  STATIC_ASSET_CACHE,
  isSkipWaitingMessage,
  isStaticAssetRequest,
} from './pwa/swMessages'

cleanupOutdatedCaches()
precacheAndRoute(self.__WB_MANIFEST)

const navigationHandler = new NetworkFirst({
  cacheName: NAVIGATION_CACHE,
  networkTimeoutSeconds: NAVIGATION_NETWORK_TIMEOUT_SECONDS,
  plugins: [
    { cacheKeyWillBeUsed: async () => '/index.html' },
    { handlerDidError: async () => matchPrecache('/index.html') },
  ],
})

registerRoute(new NavigationRoute(navigationHandler, { denylist: NAVIGATION_DENYLIST }))

registerRoute(
  ({ url }) => isStaticAssetRequest(url, self.location.origin),
  new CacheFirst({
    cacheName: STATIC_ASSET_CACHE,
    plugins: [
      new CacheableResponsePlugin({ statuses: [200] }),
      new ExpirationPlugin({ maxEntries: 150, maxAgeSeconds: 30 * 24 * 60 * 60, purgeOnQuotaError: true }),
    ],
  }),
)

self.addEventListener('message', (event) => {
  if (isSkipWaitingMessage(event.data)) self.skipWaiting()
})

self.addEventListener('activate', (event) => event.waitUntil(self.clients.claim()))
