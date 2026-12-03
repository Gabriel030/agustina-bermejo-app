import { beforeEach, describe, expect, it, vi } from 'vitest'

const captured = vi.hoisted(() => ({ precacheOptions: undefined, navigationHandler: undefined }))

vi.mock('workbox-precaching', async (importOriginal) => {
  const original = await importOriginal()
  return {
    ...original,
    cleanupOutdatedCaches: vi.fn(),
    precacheAndRoute: vi.fn((manifest, options) => {
      captured.precacheOptions = options
    }),
    matchPrecache: vi.fn(),
  }
})

vi.mock('workbox-routing', () => ({
  registerRoute: vi.fn(),
  NavigationRoute: class {
    constructor(handler) {
      captured.navigationHandler = handler
    }
  },
}))

vi.mock('workbox-strategies', () => ({
  CacheFirst: class {},
  NetworkOnly: class {
    constructor(options) {
      this.options = options
    }
  },
}))

vi.mock('workbox-expiration', () => ({ ExpirationPlugin: class {} }))
vi.mock('workbox-cacheable-response', () => ({ CacheableResponsePlugin: class {} }))

describe('service worker navigation behavior', () => {
  beforeEach(async () => {
    vi.resetModules()
    globalThis.self.__WB_MANIFEST = [{ url: 'index.html', revision: 'r1' }]
    globalThis.self.addEventListener = vi.fn()
    await import('../sw.js')
  })

  it('doesNotServeNavigationsFromThePrecacheSoTheyReachTheNetwork', async () => {
    const { PrecacheController, PrecacheRoute } = await vi.importActual('workbox-precaching')
    const controller = new PrecacheController()
    controller.addToCacheList(globalThis.self.__WB_MANIFEST)
    const route = new PrecacheRoute(controller, captured.precacheOptions)
    const matchFor = (path) => {
      const url = new URL(path, globalThis.location.origin)
      return route.match({ url, request: new Request(url) })
    }
    expect(matchFor('/')).toBeUndefined()
    expect(matchFor('/director/alumnos')).toBeUndefined()
    expect(matchFor('/index.html')).toBeDefined()
  })

  it('routesNavigationsToTheNetworkWithATimeoutAndTheShellAsOfflineFallback', async () => {
    const { matchPrecache } = await import('workbox-precaching')
    matchPrecache.mockResolvedValue('shell')
    const strategy = captured.navigationHandler
    expect(strategy.options.networkTimeoutSeconds).toBe(3)
    expect(strategy.options.cacheName).toBeUndefined()
    const [plugin] = strategy.options.plugins
    await expect(plugin.handlerDidError()).resolves.toBe('shell')
    expect(matchPrecache).toHaveBeenCalledWith('/index.html')
  })
})
