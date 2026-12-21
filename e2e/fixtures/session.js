import { expect } from '@playwright/test';
import { LoginPage } from '../pages/LoginPage.js';
import { BackendApi } from './api.js';

export async function signedInPage(browser, role, homePattern) {
  const context = await browser.newContext();
  const page = await context.newPage();
  const loginPage = new LoginPage(page);
  await loginPage.open();
  await loginPage.signInAs(role);
  await expect(page).toHaveURL(homePattern);
  return { context, page };
}

export async function acceptFirstLoginNotices(request, role) {
  const api = await BackendApi.as(request, role);
  await api.attempt('PUT', '/me/contact-consents', { channel: 'EMAIL', category: 'INSTITUTIONAL', granted: true });
  await api.attempt('POST', '/me/legal-acceptances');
}

export async function removeOwnPasskeys(request, role) {
  const api = await BackendApi.as(request, role);
  const { body } = await api.get('/me/passkeys');
  for (const passkey of body.items) {
    await api.attempt('DELETE', `/me/passkeys/${passkey.id}`);
  }
}
