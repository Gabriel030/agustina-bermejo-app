import { test, expect } from '@playwright/test';
import { BackendApi } from '../../fixtures/api.js';
import { BACKEND_URL, PASSWORD } from '../../fixtures/accounts.js';
import { acceptInstitutionalNotices } from '../../fixtures/crm.js';
import { LoginPage } from '../../pages/LoginPage.js';
import { markEmailAsUnverified, verificationMailCount, verificationTokenSentTo } from '../../fixtures/mailOutbox.js';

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

  test('the verification link sent by mail verifies the account and then the reservation is accepted', async ({ page, request }) => {
    const email = `e2e.verificacion.enlace.${Date.now()}@example.com`;
    const accessToken = await registerVisitor(request, email);
    const preceptor = await BackendApi.as(request, 'preceptor');
    const session = await createSession(preceptor, 'Charla con correo verificado');
    const blocked = await reserve(request, session.id, accessToken);
    expect(blocked.status()).toBe(403);

    const token = await verificationTokenSentTo(email);
    await page.goto(`/verificar-email?token=${token}`);
    await expect(page.getByText('Email confirmado')).toBeVisible();

    const reservation = await reserve(request, session.id, accessToken);
    expect(reservation.status()).toBe(200);
    const registrants = await preceptor.get(`/informative-sessions/${session.id}/registrants`);
    expect(registrants.body).toEqual([expect.objectContaining({ email, emailVerified: true })]);
  });

  test('staff resend the verification link from the registrants list and wait ten minutes before sending another', async ({ browser, request }) => {
    const email = `e2e.verificacion.reenvio.${Date.now()}@example.com`;
    const accessToken = await registerVisitor(request, email);
    const preceptor = await BackendApi.as(request, 'preceptor');
    await acceptInstitutionalNotices(preceptor);
    const session = await createSession(preceptor, 'Charla con reenvío de enlace');
    await verifyByLink(request, email);
    expect((await reserve(request, session.id, accessToken)).status()).toBe(200);
    markEmailAsUnverified(email);
    const listed = await preceptor.get(`/informative-sessions/${session.id}/registrants`);
    expect(listed.body[0]).toMatchObject({ emailVerified: false });
    expect(listed.body[0].nextResendAt).toBeNull();
    const mailsBefore = verificationMailCount(email);

    const context = await browser.newContext({ timezoneId: 'America/Argentina/Buenos_Aires' });
    const page = await context.newPage();
    const loginPage = new LoginPage(page);
    await loginPage.open();
    await loginPage.signInAs('preceptor');
    await page.getByRole('button', { name: 'Más tarde' }).click({ timeout: 5_000 }).catch(() => {});
    await page.evaluate((path) => {
      window.history.pushState({}, '', path);
      window.dispatchEvent(new PopStateEvent('popstate'));
    }, `/preceptor/reuniones-informativas/${session.id}/inscriptos`);
    await page.getByRole('button', { name: /Reenviar enlace de verificación a/ }).first().click();
    await expect(page.getByText(/Disponible a las \d{2}:\d{2}/).first()).toBeVisible();

    const afterResend = await preceptor.get(`/informative-sessions/${session.id}/registrants`);
    expect(afterResend.body[0].nextResendAt).toBeTruthy();
    const tooSoon = await preceptor.attempt('POST', `/informative-sessions/${session.id}/registrants/${afterResend.body[0].id}/email-verification/resend`);
    expect(tooSoon.status).toBe(429);
    expect(tooSoon.body.details.nextResendAt).toBe(afterResend.body[0].nextResendAt);

    const token = await verificationTokenSentTo(email, { previousCount: mailsBefore });
    await page.goto(`/verificar-email?token=${token}`);
    await expect(page.getByText('Email confirmado')).toBeVisible();
    const verified = await preceptor.get(`/informative-sessions/${session.id}/registrants`);
    expect(verified.body[0]).toMatchObject({ emailVerified: true });
    expect(verified.body[0].nextResendAt).toBeNull();
    await context.close();
  });
});

async function createSession(preceptor, title) {
  return preceptor.post('/informative-sessions', {
    title,
    scheduledAt: '2045-03-10T18:00:00',
    modality: 'ONLINE',
    meetingUrl: 'https://meet.example.com/verificacion',
    capacity: 5,
  });
}

function reserve(request, sessionId, accessToken) {
  return request.post(`${BACKEND_URL}/informative-sessions/${sessionId}/register`, {
    headers: { Authorization: `Bearer ${accessToken}` },
  });
}

async function verifyByLink(request, email) {
  const token = await verificationTokenSentTo(email);
  const response = await request.get(`${BACKEND_URL}/verify-email`, { params: { token } });
  expect(response.ok()).toBe(true);
}
