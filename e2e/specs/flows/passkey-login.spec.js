import { test, expect } from '@playwright/test';
import { ROLES } from '../../fixtures/accounts.js';
import { acceptFirstLoginNotices, removeOwnPasskeys } from '../../fixtures/session.js';
import { attachVirtualAuthenticator } from '../../fixtures/virtualAuthenticator.js';
import { LoginPage } from '../../pages/LoginPage.js';
import { PasskeyProfilePage } from '../../pages/PasskeyProfilePage.js';

const HOME = new RegExp(`${ROLES.docente.home}$`);

async function signInWithPasswordAndActivatePasskey(page, deviceName) {
  const loginPage = new LoginPage(page);
  await loginPage.open();
  await loginPage.signInAs('docente');
  await expect(page).toHaveURL(HOME);
  const profilePage = new PasskeyProfilePage(page);
  await profilePage.open();
  await expect(profilePage.section).toBeVisible();
  await profilePage.activate(deviceName);
  await expect(page.getByText(`Listo, activaste el ingreso con huella en «${deviceName}».`)).toBeVisible();
  await expect(profilePage.devices.getByText(deviceName)).toBeVisible();
  return profilePage;
}

async function signOut(page) {
  await page.getByRole('button', { name: 'Mi cuenta' }).click();
  await page.getByRole('button', { name: 'Cerrar sesión' }).click();
  await expect(page).toHaveURL(/\/login$/);
}

test.describe('@flow passkey login', () => {
  test.describe.configure({ mode: 'serial' });

  test.beforeEach(async ({ request }) => {
    await acceptFirstLoginNotices(request, 'docente');
    await removeOwnPasskeys(request, 'docente');
  });

  test('activatedPasskeySignsInWithoutPassword', async ({ page }) => {
    const authenticator = await attachVirtualAuthenticator(page);
    await signInWithPasswordAndActivatePasskey(page, `Chromium virtual ${Date.now()}`);
    expect(await authenticator.credentials()).toHaveLength(1);
    await signOut(page);

    await page.getByRole('button', { name: 'Ingresar con huella' }).click();

    await expect(page).toHaveURL(HOME);
  });

  test('removedPasskeyNoLongerSignsIn', async ({ page }) => {
    await attachVirtualAuthenticator(page);
    const deviceName = `Chromium quitado ${Date.now()}`;
    const profilePage = await signInWithPasswordAndActivatePasskey(page, deviceName);
    await profilePage.remove(deviceName);
    await expect(profilePage.devices.getByText(deviceName)).toHaveCount(0);
    await signOut(page);

    await page.getByRole('button', { name: 'Ingresar con huella' }).click();

    await expect(page.getByText('No encontramos una huella activada para este dispositivo.', { exact: false })).toBeVisible();
    await expect(page).toHaveURL(/\/login$/);
  });

  test('failedUserVerificationKeepsThePasswordLogin', async ({ page }) => {
    const authenticator = await attachVirtualAuthenticator(page);
    await signInWithPasswordAndActivatePasskey(page, `Chromium sin verificar ${Date.now()}`);
    await authenticator.rejectUserVerification();
    await signOut(page);

    await page.getByRole('button', { name: 'Ingresar con huella' }).click();

    await expect(page.getByText('Cancelaste el ingreso con huella. Podés reintentar o usar tu contraseña.')).toBeVisible();
    await expect(page).toHaveURL(/\/login$/);
    await new LoginPage(page).signInAs('docente');
    await expect(page).toHaveURL(HOME);
  });
});
