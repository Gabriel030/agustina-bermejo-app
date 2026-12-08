import { test } from '@playwright/test';
import { mkdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { stubContractApi } from '../visual/contractStub.js';
import { HELP_CAPTURES } from './helpCaptureScreens.js';

const FIXED_TIME = '2026-11-25T15:00:00Z';
const OUTPUT_DIR = process.env.HELP_CAPTURES_DIR ?? fileURLToPath(new URL('../../test-results/help-captures/', import.meta.url));

mkdirSync(OUTPUT_DIR, { recursive: true });

async function openCapture(page, capture) {
  await page.addInitScript(([theme]) => {
    localStorage.setItem('tema', theme);
  }, ['light']);
  await page.clock.setFixedTime(FIXED_TIME);
  if (capture.roles) {
    await page.addInitScript(() => localStorage.setItem('refreshToken', 'stub-refresh'));
    await stubContractApi(page, { roles: capture.roles, overrides: capture.overrides });
  } else {
    await page.route('http://localhost:8080/**', (route) => route.fulfill({ status: 401, json: {} }));
  }
  await page.goto(capture.path);
  await capture.ready(page);
  if (capture.act) await capture.act(page);
  await page.evaluate(() => document.fonts.ready);
}

for (const capture of HELP_CAPTURES) {
  test(`captures ${capture.slug}`, async ({ page }) => {
    await openCapture(page, capture);
    await page.screenshot({
      path: `${OUTPUT_DIR}/${capture.slug}.png`,
      mask: [page.getByTestId('version-label')],
      animations: 'disabled',
      caret: 'hide',
    });
  });
}
