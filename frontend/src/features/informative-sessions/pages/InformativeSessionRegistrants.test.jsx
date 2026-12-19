import { afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { server } from '@/test/mocks/server';
import { takeContractDeviations } from '@/test/contract/withContract';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { informativeSession } from '@/test/mocks/informativeSessionHandlers';
import { InformativeSessionRegistrants } from '@/features/informative-sessions/pages/InformativeSessionRegistrants';

vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: { success: vi.fn(), error: vi.fn() } }));

const API = 'http://localhost:8080';

const session = informativeSession({ id: 1, title: 'Charla de Administración', capacity: 30, registrationCount: 2, relatedProgramId: 7 });
const cancelledSession = informativeSession({ id: 4, title: 'Charla de Finanzas', status: 'CANCELLED', capacity: null, registrationCount: 2, cancellationReason: 'La docente no puede dictarla' });
const registrants = [
  { displayName: 'Lucía Fernández', email: 'lucia@example.com', registeredAt: '2044-12-15T10:42:00' },
  { displayName: 'Mateo Ramírez', email: 'mateo@example.com', registeredAt: '2044-12-16T12:05:00' },
];

function stub({ scheduled = [session], cancelledList = [], list = registrants } = {}) {
  server.use(
    http.get(`${API}/programs`, () => HttpResponse.json([{ id: 7, name: 'Tecnicatura en Administración' }])),
    http.get(`${API}/informative-sessions`, ({ request }) =>
      HttpResponse.json(new URL(request.url).searchParams.get('status') === 'CANCELLED' ? cancelledList : scheduled)),
    http.get(`${API}/informative-sessions/:id/registrants`, () => HttpResponse.json(list)),
  );
}

function renderPage(id = 1) {
  return renderWithProviders(
    <Routes>
      <Route path="reuniones-informativas/:sessionId/inscriptos" element={<InformativeSessionRegistrants />} />
    </Routes>,
    { route: `/reuniones-informativas/${id}/inscriptos` },
  );
}

afterEach(() => vi.clearAllMocks());

describe('InformativeSessionRegistrants', () => {
  it('listsNameEmailAndRegistrationDateNextToTheSessionSummary', async () => {
    stub();
    renderPage();

    expect(await screen.findByRole('heading', { name: 'Charla de Administración' })).toBeInTheDocument();
    expect(await screen.findByText('Lucía Fernández')).toBeInTheDocument();
    expect(screen.getByText('mateo@example.com')).toBeInTheDocument();
    expect(screen.getByText('15/12/2044 10:42')).toBeInTheDocument();
    expect(screen.getByText('Tecnicatura en Administración')).toBeInTheDocument();
    expect(screen.getByText('de 30')).toBeInTheDocument();
  });

  it('filtersTheListBySearchOverNameAndEmail', async () => {
    const user = userEvent.setup();
    stub();
    renderPage();

    await screen.findByText('Lucía Fernández');
    await user.type(screen.getByRole('searchbox', { name: 'Buscar inscriptos' }), 'mateo');

    await waitFor(() => expect(screen.queryByText('Lucía Fernández')).not.toBeInTheDocument());
    expect(screen.getByText('Mateo Ramírez')).toBeInTheDocument();
  });

  it('showsAnEmptyStateAndDisablesTheExportWhenNobodyRegistered', async () => {
    stub({ list: [] });
    renderPage();

    expect(await screen.findByText('Nadie reservó lugar todavía')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Exportar CSV' })).toBeDisabled();
  });

  it('downloadsTheCsvAndConfirmsWithAToast', async () => {
    const user = userEvent.setup();
    stub();
    const csvCalls = vi.fn();
    server.use(
      http.get(`${API}/informative-sessions/1/registrants.csv`, () => {
        csvCalls();
        return new HttpResponse('Nombre,Correo\n', {
          headers: { 'Content-Type': 'text/csv', 'Content-Disposition': 'attachment; filename="inscriptos-reunion-1.csv"' },
        });
      }),
    );
    URL.createObjectURL = vi.fn(() => 'blob:csv');
    URL.revokeObjectURL = vi.fn();
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {});
    renderPage();

    await screen.findByText('Lucía Fernández');
    await user.click(screen.getByRole('button', { name: 'Exportar CSV' }));

    await waitFor(() => expect(toast.success).toHaveBeenCalledWith('Se descargó inscriptos-reunion-1.csv'));
    expect(csvCalls).toHaveBeenCalledTimes(1);
    expect(click).toHaveBeenCalledTimes(1);
    click.mockRestore();
  });

  it('warnsWhenTheCsvDownloadFails', async () => {
    const user = userEvent.setup();
    stub();
    server.use(http.get(`${API}/informative-sessions/1/registrants.csv`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderPage();

    await screen.findByText('Lucía Fernández');
    await user.click(screen.getByRole('button', { name: 'Exportar CSV' }));

    await waitFor(() => expect(toast.error).toHaveBeenCalledWith('No pudimos descargar el CSV. Probá de nuevo.'));
  });

  it('showsTheCancellationReasonOfACancelledSession', async () => {
    stub({ scheduled: [], cancelledList: [cancelledSession] });
    renderPage(4);

    expect(await screen.findByText(/Motivo: «La docente no puede dictarla»/)).toBeInTheDocument();
    expect(screen.getByText('Reunión cancelada')).toBeInTheDocument();
    takeContractDeviations();
  });

  it('tellsThereIsNoPermissionWhenTheListIsForbidden', async () => {
    stub();
    server.use(http.get(`${API}/informative-sessions/:id/registrants`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderPage();

    expect(await screen.findByText(/No tenés acceso a esta pantalla/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Exportar CSV' })).not.toBeInTheDocument();
  });

  it('saysTheSessionWasNotFoundWhenTheIdIsUnknown', async () => {
    stub();
    renderPage(999);

    expect(await screen.findByText('No encontramos esa reunión')).toBeInTheDocument();
  });
});
