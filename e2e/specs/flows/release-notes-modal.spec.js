import { test, expect } from '@playwright/test';
import { signedInPage, acceptFirstLoginNotices } from '../../fixtures/session.js';

test.describe('@flow release notes notice', () => {
  test.beforeAll(async ({ request }) => {
    await acceptFirstLoginNotices(request, 'director');
  });

  test('without notes for the role the director enters without any notice', async ({ browser }) => {
    const { context, page } = await signedInPage(browser, 'director', /\/director\/inicio$/);

    await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
    await expect(page.getByRole('dialog', { name: /versión nueva|novedades desde tu última visita/ })).toHaveCount(0);
    await context.close();
  });

  test('the student never gets the notice', async ({ browser }) => {
    const { context, page } = await signedInPage(browser, 'alumno', /\/alumno\/inicio$/);

    await expect(page.getByRole('dialog', { name: /versión nueva|novedades desde tu última visita/ })).toHaveCount(0);
    await context.close();
  });
});
