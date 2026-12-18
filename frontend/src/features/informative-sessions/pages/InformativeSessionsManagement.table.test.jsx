import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { informativeSession } from '@/test/mocks/informativeSessionHandlers';
import { InformativeSessionsManagement } from '@/features/informative-sessions/pages/InformativeSessionsManagement';

vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: { success: vi.fn(), error: vi.fn() } }));

const API = 'http://localhost:8080';

const admin = informativeSession({ id: 1, title: 'Charla de Administración', capacity: 30, registrationCount: 18, relatedProgramId: 7, modality: 'ONLINE' });
const finance = informativeSession({ id: 2, title: 'Conocé finanzas', scheduledAt: '2045-04-10T19:00:00', capacity: 30, registrationCount: 4, relatedProgramId: 8, modality: 'IN_PERSON' });
const past = informativeSession({ id: 3, title: 'Puertas abiertas', scheduledAt: '2020-05-01T10:00:00', capacity: 80, registrationCount: 61 });
const cancelled = informativeSession({ id: 4, title: 'Charla cancelada', status: 'CANCELLED', capacity: null, registrationCount: 12 });

function stubSessions({ scheduled = [admin, finance, past], cancelledList = [cancelled] } = {}) {
  server.use(
    http.get(`${API}/programs`, () => HttpResponse.json([{ id: 7, name: 'Tecnicatura en Administración' }, { id: 8, name: 'Tecnicatura en Finanzas' }])),
    http.get(`${API}/informative-sessions`, ({ request }) =>
      HttpResponse.json(new URL(request.url).searchParams.get('status') === 'CANCELLED' ? cancelledList : scheduled)),
  );
}

describe('InformativeSessionsManagement table', () => {
  it('showsTheCountOfEachStateInTheSegmentedControl', async () => {
    stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    const upcoming = await screen.findByRole('button', { name: /^Próximas/ });
    await waitFor(() => expect(within(upcoming).getByText('2')).toBeInTheDocument());
    expect(within(screen.getByRole('button', { name: /^Realizadas/ })).getByText('1')).toBeInTheDocument();
    expect(within(screen.getByRole('button', { name: /^Canceladas/ })).getByText('1')).toBeInTheDocument();
  });

  it('showsProgramAndModalityPillInEachRow', async () => {
    stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    const row = (await screen.findByRole('button', { name: 'Charla de Administración' })).closest('tr');
    expect(within(row).getByText('Tecnicatura en Administración')).toBeInTheDocument();
    expect(within(row).getByText('Virtual')).toBeInTheDocument();
    const inPerson = screen.getByRole('button', { name: 'Conocé finanzas' }).closest('tr');
    expect(within(inPerson).getByText('Presencial')).toBeInTheDocument();
  });

  it('searchesByMeetingOrProgramName', async () => {
    const user = userEvent.setup();
    stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    await screen.findByRole('button', { name: 'Charla de Administración' });
    await user.type(screen.getByPlaceholderText('Buscar por reunión o carrera'), 'finanzas');

    await waitFor(() => expect(screen.queryByRole('button', { name: 'Charla de Administración' })).not.toBeInTheDocument());
    expect(screen.getByRole('button', { name: 'Conocé finanzas' })).toBeInTheDocument();
  });

  it('cancelsFromTheRowAfterConfirmingAndOnlyForUpcomingMeetings', async () => {
    const user = userEvent.setup();
    stubSessions();
    const cancelCalls = vi.fn();
    server.use(http.post(`${API}/informative-sessions/1/cancel`, () => {
      cancelCalls();
      return HttpResponse.json(informativeSession({ id: 1, status: 'CANCELLED' }));
    }));
    renderWithProviders(<InformativeSessionsManagement />);

    await user.click(await screen.findByRole('button', { name: 'Cancelar reunión Charla de Administración' }));
    const confirmation = await screen.findByRole('alertdialog', { name: '¿Cancelar esta reunión?' });
    expect(cancelCalls).not.toHaveBeenCalled();
    await user.click(within(confirmation).getByRole('button', { name: 'Cancelar reunión' }));

    await waitFor(() => expect(cancelCalls).toHaveBeenCalledTimes(1));
    await user.click(screen.getByRole('button', { name: /^Realizadas/ }));
    await screen.findByRole('button', { name: 'Puertas abiertas' });
    expect(screen.queryByRole('button', { name: /^Cancelar reunión / })).not.toBeInTheDocument();
  });

  it('showsAnEmptyStateWithoutASecondCreateButtonWhenTheSearchFindsNothing', async () => {
    const user = userEvent.setup();
    stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    await screen.findByRole('button', { name: 'Charla de Administración' });
    await user.type(screen.getByPlaceholderText('Buscar por reunión o carrera'), 'zzz');

    expect(await screen.findByText('Ninguna reunión coincide con la búsqueda')).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: 'Nueva reunión' })).toHaveLength(1);
    await user.click(screen.getByRole('button', { name: 'Limpiar búsqueda' }));
    expect(await screen.findByRole('button', { name: 'Charla de Administración' })).toBeInTheDocument();
  });
});
