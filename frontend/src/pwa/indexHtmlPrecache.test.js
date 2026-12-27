import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { cwd } from 'node:process'
import { describe, expect, it } from 'vitest'
import { selectCriticalEntries } from '../../pwa.precache.js'
import { NAVIGATION_DENYLIST } from './swMessages.js'

const viteConfig = readFileSync(resolve(cwd(), 'vite.config.js'), 'utf8')
const serviceWorker = readFileSync(resolve(cwd(), 'src/sw.js'), 'utf8')

function globExtensions() {
  const pattern = viteConfig.match(/globPatterns:\s*\['([^']+)'\]/)[1]
  return pattern.match(/\{([^}]+)\}/)[1].split(',')
}

describe('index.html in the service worker precache', () => {
  it('globsHtmlFilesIntoTheInjectedManifest', () => {
    expect(globExtensions()).toContain('html')
  })

  it('keepsIndexHtmlInTheCriticalManifest', () => {
    const entries = [{ url: 'index.html' }, { url: 'assets/recharts-abc12345.js' }]
    expect(selectCriticalEntries(entries).manifest).toContainEqual({ url: 'index.html' })
  })

  it('neverServesNavigationsFromTheStaticNonceOfThePrecacheWhileOnline', () => {
    expect(serviceWorker).toContain('precacheAndRoute(self.__WB_MANIFEST, { directoryIndex: null })')
    expect(serviceWorker).not.toContain('createHandlerBoundToURL')
  })
})

describe('dynamic web manifest and the service worker', () => {
  it('doesNotPrecacheTheWebManifest', () => {
    expect(globExtensions()).not.toContain('webmanifest')
  })

  it('neverRoutesTheWebManifestThroughTheNavigationFallback', () => {
    expect(NAVIGATION_DENYLIST.some((pattern) => pattern.test('/manifest.webmanifest'))).toBe(true)
  })
})
