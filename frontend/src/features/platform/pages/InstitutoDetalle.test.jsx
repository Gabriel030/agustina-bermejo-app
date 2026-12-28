import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { resetCircuits, setRetrySleep } from '@/api/client';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { instituteHealthStatus } from '@/test/fixtures/platformInstanceReport';
import { InstitutoDetalle } from './InstitutoDetalle';

const API = 'http://localhost:8080';
const INSTITUTES_URL = `${API}/platform/institutes`;

const institute = {
  id: 2,
  name: 'Instituto Belgrano',
  webAddress: 'https://belgrano.example.org',
  environment: 'PROD',
  hostLabel: null,
  appVersion: '1.42.0',
  lastSeenAt: '2026-12-18T10:00:00',
  connectionState: 'CONNECTED',
  health: instituteHealthStatus(),
  lastReportAt: '2026-12-18T10:00:00',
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
    await userEvent.setup().click(await screen.findByRole('tab', { name: 'Módulos' }));

    expect(await screen.findByRole('heading', { name: 'Instituto Belgrano' })).toBeInTheDocument();
    expect(screen.getByText('Solo desde la instalación')).toBeInTheDocument();
    expect(screen.getByText('Pendiente de aplicar')).toBeInTheDocument();
    expect(screen.getByRole('switch', { name: 'Factura electrónica' })).toBeDisabled();
    expect(screen.getByRole('switch', { name: 'Estadísticas' })).toBeEnabled();
    expect(screen.queryByRole('switch', { name: 'Facturación' })).not.toBeInTheDocument();
  });

  it('warnsThatChangesStayPendingWhileTheInstituteIsOffline', async () => {
    server.use(http.get(INSTITUTES_URL, () => HttpResponse.json([{ ...institute, connectionState: 'OFFLINE' }])));
    renderPage();

    expect(await screen.findByText('El instituto está sin conexión')).toBeInTheDocument();
  });

  it('showsNoOfflineWarningWhileTheInstituteIsConnected', async () => {
    renderPage();

    await screen.findByRole('heading', { name: 'Instituto Belgrano' });
    expect(screen.queryByText('El instituto está sin conexión')).not.toBeInTheDocument();
  });

  it('linksToTheSameInstituteRegisteredInTheOtherEnvironment', async () => {
    server.use(
      http.get(INSTITUTES_URL, () => HttpResponse.json([{ ...institute, environment: 'PROD' }, { ...institute, id: 7, environment: 'DEV', hostLabel: 'pc-servidor' }])),
    );
    renderPage();

    expect(await screen.findByRole('link', { name: 'También registrado en Desarrollo' })).toHaveAttribute('href', '/platform_admin/institutos/7');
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
    await userEvent.setup().click(await screen.findByRole('tab', { name: 'Módulos' }));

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
    await userEvent.setup().click(await screen.findByRole('tab', { name: 'Módulos' }));

    await user.click(await screen.findByRole('switch', { name: 'Estadísticas' }));
    const dialog = await screen.findByRole('dialog', { name: 'Activar Estadísticas' });
    await user.type(within(dialog).getByPlaceholderText('Motivo del cambio'), 'Pedido del instituto');
    await user.click(within(dialog).getByRole('button', { name: 'Pedir cambio' }));

    expect(await within(dialog).findByText('La función ya estaba en ese estado.')).toBeInTheDocument();
  });

  it('showsTheLastReportOfTheInstanceInTheHealthTab', async () => {
    renderPage();
    await userEvent.setup().click(await screen.findByRole('tab', { name: 'Salud' }));

    expect(await screen.findByRole('heading', { name: /Último reporte hace/ })).toBeInTheDocument();
    expect(screen.getByRole('region', { name: 'Servidor' })).toBeInTheDocument();
  });

  it('showsTheMetricsChartsAndTheRoutesInTheMetricsTab', async () => {
    renderPage();
    await userEvent.setup().click(await screen.findByRole('tab', { name: 'Métricas' }));

    expect(await screen.findByRole('heading', { name: 'Latencia p95' })).toBeInTheDocument();
    expect(screen.getByRole('group', { name: 'Rango de tiempo' })).toBeInTheDocument();
    expect(await screen.findByRole('table', { name: 'Rutas del rango elegido' })).toBeInTheDocument();
  });

  it('listsTheHistoryWithTheRejectedResult', async () => {
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('tab', { name: 'Historial' }));
    expect(await screen.findByText('Rechazado por el instituto')).toBeInTheDocument();
    expect(screen.getAllByText('Pablo Plataforma')).toHaveLength(2);
  });

  it('regeneratesTheCredentialWithAReasonAndShowsTheNewOneOnce', async () => {
    let body;
    server.use(
      http.post(`${INSTITUTES_URL}/2/credential/regeneration`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ instituteId: 2, credential: 'nueva-credencial-123' }, { status: 201 });
      }),
    );
    const writeText = vi.fn().mockResolvedValue();
    Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true });
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('tab', { name: 'Credencial' }));
    expect(screen.getByText(/Qué se invalida/)).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Revocar y generar otra' }));
    const dialog = await screen.findByRole('dialog', { name: /Revocar y generar otra credencial/ });
    await user.type(within(dialog).getByPlaceholderText('Motivo de la revocación'), 'corto');
    await user.click(within(dialog).getByRole('button', { name: 'Revocar y generar otra' }));
    expect(await within(dialog).findByText('El motivo debe tener al menos 10 caracteres.')).toBeInTheDocument();
    expect(body).toBeUndefined();

    await user.type(within(dialog).getByPlaceholderText('Motivo de la revocación'), ' filtrada en un chat');
    await user.click(within(dialog).getByRole('button', { name: 'Revocar y generar otra' }));

    const result = await screen.findByRole('dialog', { name: 'Credencial nueva' });
    expect(body).toEqual({ reason: 'corto filtrada en un chat' });
    expect(within(result).getByTestId('institute-credential')).toHaveTextContent('nueva-credencial-123');
    expect(within(result).getByRole('button', { name: 'Ya la copié' })).toBeDisabled();
    await user.click(within(result).getByRole('button', { name: 'Copiar' }));
    expect(await within(result).findByText('Copiada')).toBeInTheDocument();
    await user.click(within(result).getByRole('button', { name: 'Ya la copié' }));
    expect(screen.queryByText('nueva-credencial-123')).not.toBeInTheDocument();
  });

  it.each([
    [403, 'No tenés permiso para revocar esta credencial. Verificá tu sesión y la verificación en dos pasos.'],
    [409, 'Otra persona ya cambió la credencial de este instituto. Recargá la pantalla para ver el estado actual.'],
  ])('showsAClearMessageWhenRegenerationFailsWith%i', async (status, message) => {
    server.use(http.post(`${INSTITUTES_URL}/2/credential/regeneration`, () => HttpResponse.json({ code: status === 403 ? 'ACCESS_DENIED_TEST' : 'CONFLICT_TEST', retryable: false }, { status })));
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('tab', { name: 'Credencial' }));
    await user.click(screen.getByRole('button', { name: 'Revocar y generar otra' }));
    const dialog = await screen.findByRole('dialog', { name: /Revocar y generar otra credencial/ });
    await user.type(within(dialog).getByPlaceholderText('Motivo de la revocación'), 'Rotación preventiva');
    await user.click(within(dialog).getByRole('button', { name: 'Revocar y generar otra' }));

    expect(await within(dialog).findByText(message)).toBeInTheDocument();
    expect(screen.queryByRole('dialog', { name: 'Credencial nueva' })).not.toBeInTheDocument();
  });

  it('savesTheEditedNameAndWebAddressAfterReviewingTheChanges', async () => {
    let body;
    server.use(
      http.put(`${INSTITUTES_URL}/2`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ id: 2, ...body });
      }),
    );
    const user = userEvent.setup();
    renderPage();

    const review = await screen.findByRole('button', { name: 'Revisar cambios' });
    expect(review).toBeDisabled();
    expect(screen.getByText('Sin cambios por aplicar')).toBeInTheDocument();
    const web = screen.getByLabelText('Dirección web');
    await user.clear(web);
    await user.type(web, 'https://nuevo.example.org');
    expect(screen.getByText('Cambios por aplicar')).toBeInTheDocument();
    await user.click(review);
    const dialog = await screen.findByRole('alertdialog', { name: 'Revisar cambios' });
    expect(within(dialog).getByText(/Dirección web:/).closest('li')).toHaveTextContent('https://belgrano.example.org → https://nuevo.example.org');
    await user.click(within(dialog).getByRole('button', { name: 'Aplicar' }));

    await vi.waitFor(() => expect(body).toEqual({ name: 'Instituto Belgrano', webAddress: 'https://nuevo.example.org' }));
  });

  it('refusesAnAddressThatIsNotHttp', async () => {
    const user = userEvent.setup();
    renderPage();

    const web = await screen.findByLabelText('Dirección web');
    await user.clear(web);
    await user.type(web, 'ftp://x.org');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await user.click(await screen.findByRole('button', { name: 'Aplicar' }));

    expect(await screen.findByText('Ingresá una dirección que empiece con https://')).toBeInTheDocument();
  });

  it('discardsTheEditsAfterConfirming', async () => {
    const user = userEvent.setup();
    renderPage();

    const name = await screen.findByLabelText('Nombre');
    await user.type(name, ' Sur');
    await user.click(screen.getByRole('button', { name: 'Descartar' }));
    const dialog = await screen.findByRole('alertdialog', { name: '¿Descartar los cambios?' });
    await user.click(within(dialog).getByRole('button', { name: 'Descartar' }));

    expect(name).toHaveValue('Instituto Belgrano');
  });

  it('listsTheAdminsWithPendingChangesAndRequestsANewOne', async () => {
    let body;
    server.use(
      http.get(`${INSTITUTES_URL}/2/admins`, () => HttpResponse.json({
        admins: [{ email: 'ana@example.org', fullName: 'Ana Paz', active: true, reportedAt: '2026-12-18T10:00:00' }],
        commands: [{ id: 5, type: 'CREATE', email: 'leo@example.org', fullName: 'Leo Gil', status: 'PENDING', requestedAt: '2026-12-18T10:05:00' }],
      })),
      http.post(`${INSTITUTES_URL}/2/admins`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ commandId: 6 }, { status: 202 });
      }),
    );
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('tab', { name: 'ADMINs' }));
    expect(await screen.findByText('Ana Paz')).toBeInTheDocument();
    expect(screen.getByText('Alta de ADMIN · Leo Gil')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Agregar ADMIN' }));
    const dialog = await screen.findByRole('dialog', { name: 'Agregar ADMIN' });
    await user.type(within(dialog).getByLabelText('Nombre', { exact: true }), 'Leo');
    await user.type(within(dialog).getByLabelText('Apellido'), 'Gil');
    await user.type(within(dialog).getByLabelText('Mail'), 'leo2@example.org');
    await user.type(within(dialog).getByLabelText('Número de documento'), '30222333');
    await user.click(within(dialog).getByRole('button', { name: 'Agregar' }));

    await vi.waitFor(() => expect(body).toEqual({ firstName: 'Leo', lastName: 'Gil', email: 'leo2@example.org', documentType: 'DNI', documentNumber: '30222333' }));
  });

it('offersToCreateAnAdminOnlyWhileTheInstituteHasNone', async () => {
  server.use(
    http.get(`${INSTITUTES_URL}/2/admins`, () => HttpResponse.json({ admins: [], commands: [] })),
  );
  const user = userEvent.setup();
  renderPage();

  await user.click(await screen.findByRole('tab', { name: 'ADMINs' }));

  expect(await screen.findByRole('button', { name: 'Crear ADMIN' })).toBeInTheDocument();
  expect(screen.queryByRole('button', { name: 'Agregar ADMIN' })).not.toBeInTheDocument();
});

  it('asksToDeactivateAnAdminFromItsSheet', async () => {
    let body;
    server.use(
      http.get(`${INSTITUTES_URL}/2/admins`, () => HttpResponse.json({
        admins: [{ email: 'ana@example.org', fullName: 'Ana Paz', active: true, reportedAt: '2026-12-18T10:00:00' }, { email: 'leo@example.org', fullName: 'Leo Gil', active: true, reportedAt: '2026-12-18T10:00:00' }],
        commands: [],
      })),
      http.post(`${INSTITUTES_URL}/2/admins/deactivation`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ commandId: 7 }, { status: 202 });
      }),
    );
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('tab', { name: 'ADMINs' }));
    await user.click(await screen.findByText('Ana Paz'));
    await user.click(await screen.findByRole('button', { name: 'Dar de baja' }));

    await vi.waitFor(() => expect(body).toEqual({ email: 'ana@example.org' }));
  });

  it('saysSoWhenTheInstituteDoesNotExist', async () => {
    renderPage('99');

    expect(await screen.findByText('No encontramos ese instituto')).toBeInTheDocument();
  });
});
