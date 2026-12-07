import { defineConfig } from '@playwright/test';

const port = process.env.E2E_HELP_CAPTURES_PORT ?? '4182';

export default defineConfig({
  testDir: './specs/help-captures',
  fullyParallel: false,
  workers: 1,
  timeout: 60_000,
  reporter: [['list']],
  expect: { timeout: 15_000 },
  use: {
    baseURL: `http://localhost:${port}`,
    locale: 'es-AR',
    timezoneId: 'America/Argentina/Buenos_Aires',
    reducedMotion: 'reduce',
    viewport: { width: 1280, height: 800 },
    deviceScaleFactor: 2,
    launchOptions: process.env.E2E_CHROMIUM_PATH ? { executablePath: process.env.E2E_CHROMIUM_PATH } : {},
  },
  projects: [{ name: 'chromium', use: { browserName: 'chromium' } }],
  webServer: {
    command: `npm run build && npm run preview -- --port ${port} --strictPort`,
    cwd: '../frontend',
    url: `http://localhost:${port}/login`,
    timeout: 300_000,
    reuseExistingServer: false,
  },
});
