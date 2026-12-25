import { test, expect } from '@playwright/test';
import { signedInPage, acceptFirstLoginNotices } from '../../fixtures/session.js';

test.describe('@flow release notes page', () => {
  test.beforeAll(async ({ request }) => {
    await acceptFirstLoginNotices(request, 'director');
  });

  test('the director opens Novedades from the user menu and sees the history screen', async ({ browser }) => {
    const { context, page } = await signedInPage(browser, 'director', /\/director\/inicio$/);

    await page.getByRole('button', { name: /Mi cuenta/ }).click();
    await page.getByRole('link', { name: /^Novedades/ }).click();

    await expect(page).toHaveURL(/\/novedades$/);
    await expect(page.getByRole('heading', { level: 1, name: 'Novedades' })).toBeVisible();
    await expect(page.getByText('Ves solo las novedades que aplican a tu rol (Director).')).toBeVisible();
    await context.close();
  });

  test('the student has no Novedades entry in the user menu', async ({ browser }) => {
    const { context, page } = await signedInPage(browser, 'alumno', /\/alumno\/inicio$/);

    await page.getByRole('button', { name: /Mi cuenta/ }).click();

    await expect(page.getByRole('link', { name: /^Novedades/ })).toHaveCount(0);
    await context.close();
  });
});
