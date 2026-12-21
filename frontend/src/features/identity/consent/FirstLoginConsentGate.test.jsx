import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { FirstLoginConsentGate } from './FirstLoginConsentGate';

const API = 'http://localhost:8080';

const withoutRecord = () =>
  HttpResponse.json([
    { channel: 'EMAIL', category: 'INSTITUTIONAL', granted: false, recordedAt: '2026-11-17T10:00:00Z', hasRecord: false },
    { channel: 'EMAIL', category: 'PROMOTIONAL', granted: false, recordedAt: '2026-11-17T10:00:00Z', hasRecord: false },
  ]);

const DOCUMENTS = [
  { type: 'TERMS', version: '2026-11-01', path: '/legal/terminos' },
  { type: 'PRIVACY', version: '2026-11-01', path: '/legal/privacidad' },
];

function pendingBody(overrides = {}) {
  return {
    documents: DOCUMENTS,
    suggestedDeadline: '2026-11-30',
    gracePeriodExpired: false,
    guardianConfirmationRequired: false,
    ...overrides,
  };
}

const consentSaved = () =>
  http.put(`${API}/me/contact-consents`, async ({ request }) => {
    const body = await request.json();
    return HttpResponse.json({ ...body, recordedAt: '2026-11-17T10:00:00Z', hasRecord: true });
  });

const logout = vi.fn();

vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: { id: 1 }, logout }) }));

function renderGate() {
  return renderWithProviders(
    <FirstLoginConsentGate>
      <p>Contenido de la app</p>
    </FirstLoginConsentGate>,
  );
}

describe('FirstLoginConsentGate', () => {
  it('first login prompt shows only when there is no record', async () => {
    server.use(http.get(`${API}/me/contact-consents`, withoutRecord));
    renderGate();

    expect(await screen.findByText(/antes de seguir, aceptá los avisos/i)).toBeInTheDocument();
    expect(screen.queryByText('Contenido de la app')).not.toBeInTheDocument();
  });

  it('google registered account sees the first login prompt', async () => {
    server.use(http.get(`${API}/me/contact-consents`, withoutRecord));
    renderGate();

    expect(await screen.findByRole('checkbox', { name: /avisos institucionales/i })).not.toBeChecked();
    expect(screen.getByRole('button', { name: 'Continuar' })).toBeDisabled();
  });

  it('does not show the prompt when a record already exists', async () => {
    renderGate();

    expect(await screen.findByText('Contenido de la app')).toBeInTheDocument();
    expect(screen.queryByText(/antes de seguir, aceptá los avisos/i)).not.toBeInTheDocument();
  });

  it('continue stays blocked until accepting and then records the consent and closes the prompt', async () => {
    const captured = {};
    server.use(
      http.get(`${API}/me/contact-consents`, withoutRecord),
      http.put(`${API}/me/contact-consents`, async ({ request }) => {
        captured.body = await request.json();
        return HttpResponse.json({ ...captured.body, source: undefined, recordedAt: '2026-11-17T10:00:00Z', hasRecord: true });
      }),
    );
    const user = userEvent.setup();
    renderGate();

    const notices = await screen.findByRole('checkbox', { name: /avisos institucionales/i });
    expect(notices).not.toBeChecked();
    expect(screen.getByRole('button', { name: 'Continuar' })).toBeDisabled();
    expect(screen.queryByRole('button', { name: /omitir/i })).not.toBeInTheDocument();

    await user.click(notices);
    await user.click(screen.getByRole('button', { name: 'Continuar' }));

    expect(await screen.findByText('Contenido de la app')).toBeInTheDocument();
    expect(captured.body).toEqual({ channel: 'EMAIL', category: 'INSTITUTIONAL', granted: true });
  });

  it('records the consent against a backend that rejects any source other than profile', async () => {
    server.use(
      http.get(`${API}/me/contact-consents`, withoutRecord),
      http.put(`${API}/me/contact-consents`, async ({ request }) => {
        const body = await request.json();
        if (body.source !== undefined && body.source !== 'PROFILE') {
          return HttpResponse.json(errorBody('CONSENT_SOURCE_NOT_ACCEPTED'), { status: 400 });
        }
        return HttpResponse.json({ ...body, recordedAt: '2026-11-17T10:00:00Z', hasRecord: true });
      }),
    );
    const user = userEvent.setup();
    renderGate();

    await user.click(await screen.findByRole('checkbox', { name: /avisos institucionales/i }));
    await user.click(screen.getByRole('button', { name: 'Continuar' }));

    expect(await screen.findByText('Contenido de la app')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('does not render the app content while the consents are loading', async () => {
    server.use(http.get(`${API}/me/contact-consents`, async () => {
      await new Promise((resolve) => setTimeout(resolve, 200));
      return withoutRecord();
    }));
    renderGate();

    expect(screen.getByRole('status', { name: 'Cargando' })).toBeInTheDocument();
    expect(screen.queryByText('Contenido de la app')).not.toBeInTheDocument();
    expect(await screen.findByText(/antes de seguir, aceptá los avisos/i)).toBeInTheDocument();
    expect(screen.queryByText('Contenido de la app')).not.toBeInTheDocument();
  });

  it('a network error while loading does not block the app', async () => {
    server.use(http.get(`${API}/me/contact-consents`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderGate();

    expect(await screen.findByText('Contenido de la app')).toBeInTheDocument();
  });

  it('there is no promotional checkbox', async () => {
    server.use(http.get(`${API}/me/contact-consents`, withoutRecord));
    renderGate();

    await screen.findByRole('checkbox', { name: /avisos institucionales/i });
    expect(screen.getAllByRole('checkbox')).toHaveLength(1);
    expect(screen.queryByText(/promociones/i)).not.toBeInTheDocument();
  });

  it('the prompt stays open and shows an alert when saving fails', async () => {
    server.use(
      http.get(`${API}/me/contact-consents`, withoutRecord),
      http.put(`${API}/me/contact-consents`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })),
    );
    const user = userEvent.setup();
    renderGate();

    await user.click(await screen.findByRole('checkbox', { name: /avisos institucionales/i }));
    await user.click(screen.getByRole('button', { name: 'Continuar' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos guardar tu aceptación.');
    expect(screen.queryByText('Contenido de la app')).not.toBeInTheDocument();
  });

  it('offers a way out through logout', async () => {
    server.use(http.get(`${API}/me/contact-consents`, withoutRecord));
    const user = userEvent.setup();
    renderGate();

    await user.click(await screen.findByRole('button', { name: 'Cerrar sesión' }));

    expect(logout).toHaveBeenCalledTimes(1);
  });

  it('asks for the notices and the legal documents in a single step and records both', async () => {
    let accepted = 0;
    let consentBody;
    server.use(
      http.get(`${API}/me/contact-consents`, withoutRecord),
      http.get(`${API}/me/legal-acceptances/pending`, () => HttpResponse.json(pendingBody())),
      http.post(`${API}/me/legal-acceptances`, () => {
        accepted += 1;
        return HttpResponse.json(pendingBody({ documents: [] }));
      }),
      http.put(`${API}/me/contact-consents`, async ({ request }) => {
        consentBody = await request.json();
        return HttpResponse.json({ ...consentBody, recordedAt: '2026-11-17T10:00:00Z', hasRecord: true });
      }),
    );
    const user = userEvent.setup();
    renderGate();

    expect(await screen.findByRole('heading', { name: 'Antes de seguir, aceptá los avisos y los términos de uso' })).toBeInTheDocument();
    expect(screen.getAllByRole('checkbox')).toHaveLength(1);
    expect(screen.getByRole('link', { name: /Términos y condiciones/ })).toHaveAttribute('href', '/legal/terminos');
    expect(screen.getByRole('link', { name: /Política de privacidad/ })).toHaveAttribute('href', '/legal/privacidad');
    expect(screen.getByRole('button', { name: 'Continuar' })).toBeDisabled();

    await user.click(screen.getByRole('checkbox'));
    await user.click(screen.getByRole('button', { name: 'Continuar' }));

    expect(await screen.findByText('Contenido de la app')).toBeInTheDocument();
    expect(accepted).toBe(1);
    expect(consentBody).toEqual({ channel: 'EMAIL', category: 'INSTITUTIONAL', granted: true });
  });

  it('mentions only the pending document and says the other one was already accepted', async () => {
    server.use(
      http.get(`${API}/me/contact-consents`, withoutRecord),
      http.get(`${API}/me/legal-acceptances/pending`, () => HttpResponse.json(pendingBody({ documents: [DOCUMENTS[0]] }))),
    );
    renderGate();

    expect(await screen.findByRole('link', { name: /Términos y condiciones/ })).toBeInTheDocument();
    expect(screen.getByRole('checkbox')).not.toHaveAccessibleName(/Política de privacidad/);
    expect(screen.getByText(/no cambió: ya la aceptaste/)).toHaveTextContent('La Política de privacidad');
    expect(screen.getByText('Versión 2026-11-01')).toBeInTheDocument();
  });

  it('asks only for the notices when the legal documents were already accepted', async () => {
    let accepted = 0;
    server.use(
      http.get(`${API}/me/contact-consents`, withoutRecord),
      http.post(`${API}/me/legal-acceptances`, () => {
        accepted += 1;
        return HttpResponse.json(pendingBody({ documents: [] }));
      }),
      consentSaved(),
    );
    const user = userEvent.setup();
    renderGate();

    expect(await screen.findByRole('heading', { name: 'Antes de seguir, aceptá los avisos de la institución' })).toBeInTheDocument();
    expect(screen.getByText(/Ya aceptaste los/)).toHaveTextContent('Términos y condiciones');
    expect(screen.getAllByRole('link')).toHaveLength(2);

    await user.click(screen.getByRole('checkbox'));
    await user.click(screen.getByRole('button', { name: 'Continuar' }));

    expect(await screen.findByText('Contenido de la app')).toBeInTheDocument();
    expect(accepted).toBe(0);
  });

  it('does not ask for the legal documents while a guardian confirmation is pending', async () => {
    let accepted = 0;
    server.use(
      http.get(`${API}/me/contact-consents`, withoutRecord),
      http.get(`${API}/me/legal-acceptances/pending`, () => HttpResponse.json(pendingBody({ guardianConfirmationRequired: true }))),
      http.post(`${API}/me/legal-acceptances`, () => {
        accepted += 1;
        return HttpResponse.json(pendingBody({ documents: [] }));
      }),
      consentSaved(),
    );
    const user = userEvent.setup();
    renderGate();

    await user.click(await screen.findByRole('checkbox'));
    expect(screen.queryByRole('link')).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Continuar' }));

    expect(await screen.findByText('Contenido de la app')).toBeInTheDocument();
    expect(accepted).toBe(0);
  });

  it('shows the backend error and keeps the prompt open when accepting the documents fails', async () => {
    let consentCalls = 0;
    server.use(
      http.get(`${API}/me/contact-consents`, withoutRecord),
      http.get(`${API}/me/legal-acceptances/pending`, () => HttpResponse.json(pendingBody())),
      http.post(`${API}/me/legal-acceptances`, () => HttpResponse.json(errorBody('GUARDIAN_ACCEPTANCE_REQUIRED'), { status: 409 })),
      http.put(`${API}/me/contact-consents`, () => {
        consentCalls += 1;
        return HttpResponse.json({});
      }),
    );
    const user = userEvent.setup();
    renderGate();

    await user.click(await screen.findByRole('checkbox'));
    await user.click(screen.getByRole('button', { name: 'Continuar' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('La aceptación de una persona menor de edad');
    expect(screen.queryByText('Contenido de la app')).not.toBeInTheDocument();
    expect(consentCalls).toBe(0);
  });

  it('retries only the notices when the documents were saved and the notices failed', async () => {
    let accepted = 0;
    let consentCalls = 0;
    let documentsPending = true;
    server.use(
      http.get(`${API}/me/contact-consents`, withoutRecord),
      http.get(`${API}/me/legal-acceptances/pending`, () => HttpResponse.json(pendingBody({ documents: documentsPending ? DOCUMENTS : [] }))),
      http.post(`${API}/me/legal-acceptances`, () => {
        accepted += 1;
        documentsPending = false;
        return HttpResponse.json(pendingBody({ documents: [] }));
      }),
      http.put(`${API}/me/contact-consents`, async ({ request }) => {
        consentCalls += 1;
        if (consentCalls === 1) return HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 });
        const body = await request.json();
        return HttpResponse.json({ ...body, recordedAt: '2026-11-17T10:00:00Z', hasRecord: true });
      }),
    );
    const user = userEvent.setup();
    renderGate();

    await user.click(await screen.findByRole('checkbox'));
    await user.click(screen.getByRole('button', { name: 'Continuar' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos guardar tu aceptación.');

    await user.click(screen.getByRole('button', { name: 'Continuar' }));

    expect(await screen.findByText('Contenido de la app')).toBeInTheDocument();
    expect(accepted).toBe(1);
    expect(consentCalls).toBe(2);
  });
});
