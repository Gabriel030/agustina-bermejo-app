import { beforeEach, describe, expect, it } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { resetCircuits, setRetrySleep } from '@/api/client';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { InstitutoDetalle } from './InstitutoDetalle';

const API = 'http://localhost:8080';
const INSTITUTES_URL = `${API}/platform/institutes`;

const institute = {
  id: 2,
  name: 'Instituto Belgrano',
  webAddress: 'https://belgrano.example.org',
  appVersion: '1.42.0',
  lastSeenAt: '2026-12-18T10:00:00',
  connectionState: 'CONNECTED',
  modules: [
    { code: 'BILLING', enabled: true, mode: 'FULL', version: 3 },
    { code: 'ANALYTICS', enabled: false, mode: 'OFF', version: 1 },
    { code: 'FISCAL_INVOICING', enabled: true, mode: 'OFF', version: 1 },
  ],
  pendingChanges: [{ changeId: 11, code: 'FISCAL_INVOICING', enabled: false, requestedAt: '2026-12-18T10:02:00' }],
};

const history = {
  content: [
    { id: 11, code: 'FISCAL_INVOICING', enabled: false, reason: 'Pedido del instituto', requestedBy: { id: 1, fullName: 'Pablo Plataforma' }, requestedAt: '2026-12-18T10:02:00', status: 'PENDING' },
    { id: 10, code: 'ANALYTICS', enabled: true, reason: 'Prueba', requestedBy: { id: 1, fullName: 'Pablo Plataforma' }, requestedAt: '2026-12-03T11:15:00', status: 'REJECTED', resolvedAt: '2026-12-03T11:20:00', rejectionCode: 'X' },
  ],
  totalElements: 2,
  totalPages: 1,
  number: 0,
  size: 10,
};

function renderPage(id = '2') {
  return renderWithProviders(
    <Routes>
      <Route path="/platform_admin/institutos/:instituteId" element={<InstitutoDetalle />} />
    </Routes>,
    { route: `/platform_admin/institutos/${id}` },
  );
}

describe('InstitutoDetalle', () => {
  beforeEach(() => {
    resetCircuits();
    setRetrySleep(async () => {});
    server.use(
      http.get(INSTITUTES_URL, () => HttpResponse.json([institute])),
      http.get(`${INSTITUTES_URL}/2/feature-changes`, () => HttpResponse.json(history)),
    );
  });

  it('showsModulesWithPendingRequestsDisabledAndBillingLocalOnly', async () => {
    renderPage();

    expect(await screen.findByRole('heading', { name: 'Instituto Belgrano' })).toBeInTheDocument();
    expect(screen.getByText('Solo desde la instalación')).toBeInTheDocument();
    expect(screen.getByText('Pendiente de aplicar')).toBeInTheDocument();
    expect(screen.getByRole('switch', { name: 'Factura electrónica' })).toBeDisabled();
    expect(screen.getByRole('switch', { name: 'Estadísticas' })).toBeEnabled();
    expect(screen.queryByRole('switch', { name: 'Facturación' })).not.toBeInTheDocument();
  });

  it('requestsAModuleChangeWithAMandatoryReason', async () => {
    let body;
    server.use(
      http.put(`${INSTITUTES_URL}/2/features/ANALYTICS`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(history.content[0], { status: 202 });
      }),
    );
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('switch', { name: 'Estadísticas' }));
    const dialog = await screen.findByRole('dialog', { name: 'Activar Estadísticas' });
    await user.click(within(dialog).getByRole('button', { name: 'Pedir cambio' }));
    expect(within(dialog).getByText('El motivo es obligatorio.')).toBeInTheDocument();
    await user.type(within(dialog).getByPlaceholderText('Motivo del cambio'), 'Pedido del instituto');
    await user.click(within(dialog).getByRole('button', { name: 'Pedir cambio' }));

    await screen.findByRole('heading', { name: 'Instituto Belgrano' });
    expect(body).toEqual({ enabled: true, reason: 'Pedido del instituto' });
    expect(screen.queryByRole('dialog', { name: 'Activar Estadísticas' })).not.toBeInTheDocument();
  });

  it('showsTheServerErrorInsideTheDialog', async () => {
    server.use(
      http.put(`${INSTITUTES_URL}/2/features/ANALYTICS`, () =>
        HttpResponse.json({ code: 'FEATURE_ALREADY_IN_REQUESTED_STATE', retryable: false }, { status: 409 }),
      ),
    );
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('switch', { name: 'Estadísticas' }));
    const dialog = await screen.findByRole('dialog', { name: 'Activar Estadísticas' });
    await user.type(within(dialog).getByPlaceholderText('Motivo del cambio'), 'Pedido del instituto');
    await user.click(within(dialog).getByRole('button', { name: 'Pedir cambio' }));

    expect(await within(dialog).findByText('La función ya estaba en ese estado.')).toBeInTheDocument();
  });

  it('listsTheHistoryWithTheRejectedResult', async () => {
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('tab', { name: 'Historial' }));
    expect(await screen.findByText('Rechazado por el instituto')).toBeInTheDocument();
    expect(screen.getAllByText('Pablo Plataforma')).toHaveLength(2);
  });

  it('saysSoWhenTheInstituteDoesNotExist', async () => {
    renderPage('99');

    expect(await screen.findByText('No encontramos ese instituto')).toBeInTheDocument();
  });
});
