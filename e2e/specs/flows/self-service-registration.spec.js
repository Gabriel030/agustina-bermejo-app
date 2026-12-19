import { test, expect } from '@playwright/test';
import { PASSWORD } from '../../fixtures/accounts.js';
import { LoginPage } from '../../pages/LoginPage.js';
import { RegistrationPage } from '../../pages/RegistrationPage.js';

test.describe('@flow self service registration', () => {
  function newVisitor() {
    const unique = `${Date.now()}${Math.floor(Math.random() * 1000)}`;
    return { firstName: 'Lucía', lastName: 'Registro', email: `e2e.registro.${unique}@example.com`, password: PASSWORD };
  }

  test('aVisitorRegistersLandsOnTheCatalogAndCanSignInAgain', async ({ page }) => {
    const visitor = newVisitor();
    const registration = new RegistrationPage(page);
    await registration.open();
    await registration.fillAdult(visitor);

    await registration.submitButton.click();

    await expect(page).toHaveURL(/\/catalogo/);
    await expect(page.getByRole('heading', { name: 'Oferta académica' })).toBeVisible();

    await page.context().clearCookies();
    await page.evaluate(() => window.localStorage.clear());
    const login = new LoginPage(page);
    await login.open();
    await login.identifierInput.fill(visitor.email);
    await login.passwordInput.fill(visitor.password);
    await login.submitButton.click();

    await expect(page).toHaveURL(/\/catalogo/);
  });

  test('registeringWithAnExistingEmailShowsTheConflictAndStaysOnTheForm', async ({ page }) => {
    const visitor = newVisitor();
    const first = new RegistrationPage(page);
    await first.open();
    await first.fillAdult(visitor);
    await first.submitButton.click();
    await expect(page).toHaveURL(/\/catalogo/);

    const secondContext = await page.context().browser().newContext();
    const secondPage = await secondContext.newPage();
    const second = new RegistrationPage(secondPage);
    await second.open();
    await second.fillAdult(visitor);
    await second.submitButton.click();

    await expect(secondPage).toHaveURL(/\/registrarse/);
    await expect(secondPage.getByRole('alert').filter({ hasText: 'No pudimos crear tu cuenta' })).toBeVisible();
    await secondContext.close();
  });

  test('theSubmitButtonStaysDisabledUntilTheNoticesAreAccepted', async ({ page }) => {
    const registration = new RegistrationPage(page);
    await registration.open();

    await expect(registration.submitButton).toBeDisabled();
    await registration.noticesCheckbox.check();
    await expect(registration.submitButton).toBeEnabled();
  });
});
