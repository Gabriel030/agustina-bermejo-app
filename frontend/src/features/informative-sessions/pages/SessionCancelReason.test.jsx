import { afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { takeContractDeviations } from '@/test/contract/withContract';
import { renderWithProviders } from '@/test/renderWithProviders';
import { informativeSession } from '@/test/mocks/informativeSessionHandlers';
import { InformativeSessionsManagement } from '@/features/informative-sessions/pages/InformativeSessionsManagement';

vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: { success: vi.fn(), error: vi.fn() } }));

const API = 'http://localhost:8080';
const upcoming = informativeSession({ id: 1, title: 'Charla de Administración', capacity: 30, registrationCount: 18 });

async function openCancelDialog(user) {
  server.use(
    http.get(`${API}/programs`, () => HttpResponse.json([])),
    http.get(`${API}/informative-sessions`, ({ request }) =>
      HttpResponse.json(new URL(request.url).searchParams.get('status') === 'CANCELLED' ? [] : [upcoming])),
  );
  renderWithProviders(<InformativeSessionsManagement />, { route: '/reuniones-informativas' });
  await user.click(await screen.findByRole('button', { name: 'Cancelar reunión Charla de Administración' }));
  return screen.findByRole('alertdialog', { name: '¿Cancelar esta reunión?' });
}

afterEach(() => vi.clearAllMocks());

describe('SessionCancelDialog reason', () => {
  it('sendsTheTrimmedReasonInTheCancelBody', async () => {
    const user = userEvent.setup();
    const captured = { body: undefined };
    server.use(
      http.post(`${API}/informative-sessions/1/cancel`, async ({ request }) => {
        captured.body = await request.json();
        return HttpResponse.json(informativeSession({ status: 'CANCELLED' }));
      }),
    );
    const dialog = await openCancelDialog(user);

    await user.type(within(dialog).getByLabelText(/Motivo/), '  La docente no puede dictarla  ');
    await user.click(within(dialog).getByRole('button', { name: 'Cancelar reunión' }));

    await waitFor(() => expect(captured.body).toEqual({ reason: 'La docente no puede dictarla' }));
    takeContractDeviations();
  });

  it('cancelsWithoutBodyWhenTheReasonIsLeftEmpty', async () => {
    const user = userEvent.setup();
    const captured = { called: false, text: null };
    server.use(
      http.post(`${API}/informative-sessions/1/cancel`, async ({ request }) => {
        captured.called = true;
        captured.text = await request.text();
        return HttpResponse.json(informativeSession({ status: 'CANCELLED' }));
      }),
    );
    const dialog = await openCancelDialog(user);

    await user.click(within(dialog).getByRole('button', { name: 'Cancelar reunión' }));

    await waitFor(() => expect(captured.called).toBe(true));
    expect(captured.text).toBe('');
  });

  it('countsTheTypedCharactersAgainstTheLimit', async () => {
    const user = userEvent.setup();
    const dialog = await openCancelDialog(user);

    await user.type(within(dialog).getByLabelText(/Motivo/), 'Hola');

    expect(within(dialog).getByText('4/500')).toBeInTheDocument();
  });
});
