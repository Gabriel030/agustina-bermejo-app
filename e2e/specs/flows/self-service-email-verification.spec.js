import { test, expect } from '@playwright/test';
import { BackendApi } from '../../fixtures/api.js';
import { BACKEND_URL, PASSWORD } from '../../fixtures/accounts.js';

async function registerVisitor(request, email) {
  const institutions = await (await request.get(`${BACKEND_URL}/institutions`)).json();
  const response = await request.post(`${BACKEND_URL}/auth/register`, {
    data: {
      nombre: 'Lucía',
      apellido: 'Paredes',
      email,
      username: email,
      password: PASSWORD,
      institutionId: institutions[0].id,
      birthDate: '2000-01-15',
      acceptedTerms: true,
      acceptedPrivacy: true,
      acceptedInstitutionalNotices: true,
    },
  });
  expect(response.status()).toBe(201);
  return (await response.json()).accessToken;
}

test.describe('@flow self-service email verification', () => {
  test('a new account cannot reserve an informative session until the email is verified', async ({ request }) => {
    const accessToken = await registerVisitor(request, `e2e.verificacion.${Date.now()}@example.com`);
    const preceptor = await BackendApi.as(request, 'preceptor');
    const session = await preceptor.post('/informative-sessions', {
      title: 'Charla del recorrido de verificación',
      scheduledAt: '2045-03-10T18:00:00',
      modality: 'ONLINE',
      meetingUrl: 'https://meet.example.com/verificacion',
      capacity: 5,
    });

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
