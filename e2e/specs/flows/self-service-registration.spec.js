import { test, expect } from '@playwright/test';
import { BackendApi } from '../../fixtures/api.js';
import { BACKEND_URL, PASSWORD } from '../../fixtures/accounts.js';

test.describe.configure({ mode: 'serial' });

test.describe('@flow self-service registration', () => {
  const email = `e2e.registro.${Date.now()}@example.com`;

  test('a visitor creates an account from the registration form and lands on the catalog', async ({ page }) => {
    await page.goto('/registrarse');
    await page.getByPlaceholder('Nombre').fill('Lucía');
    await page.getByPlaceholder('Apellido').fill('Paredes');
    await page.getByPlaceholder('tu@email.com').fill(email);
    await page.getByPlaceholder('Contraseña', { exact: true }).fill(PASSWORD);
    await page.getByPlaceholder('Repetir contraseña').fill(PASSWORD);
    await page.locator('#birth-date').fill('2000-01-15');
    await page.locator('#accepted-institutional-notices').click();
    await page.getByRole('button', { name: 'Crear cuenta' }).click();
    await expect(page).toHaveURL(/\/catalogo$/);
  });

  test('the new account cannot reserve an informative session until the email is verified', async ({ request }) => {
    const preceptor = await BackendApi.as(request, 'preceptor');
    const session = await preceptor.post('/informative-sessions', {
      title: 'Charla del recorrido de registro',
      scheduledAt: '2045-03-10T18:00:00',
      modality: 'ONLINE',
      meetingUrl: 'https://meet.example.com/registro',
      capacity: 5,
    });
    const login = await request.post(`${BACKEND_URL}/auth/login`, { data: { username: email, password: PASSWORD } });
    expect(login.ok()).toBeTruthy();
    const { accessToken } = await login.json();
    const reservation = await request.post(`${BACKEND_URL}/informative-sessions/${session.id}/register`, {
      headers: { Authorization: `Bearer ${accessToken}` },
    });
    expect(reservation.status()).toBe(403);
    expect((await reservation.json()).code).toBe('EMAIL_NOT_VERIFIED');
  });

  test('an invalid verification link explains that it expired', async ({ page }) => {
    await page.goto('/verificar-email?token=invalid-token');
    await expect(page.getByText('El enlace venció o ya se usó')).toBeVisible();
  });
});
