import { beforeEach, describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { resetCircuits, setRetrySleep } from '@/api/client';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { Institutos } from './Institutos';

const API = 'http://localhost:8080';
const INSTITUTES_URL = `${API}/platform/institutes`;

function institute(id, overrides = {}) {
  return {
    id,
    name: `Instituto ${id}`,
    webAddress: `https://instituto${id}.example.org`,
    environment: 'PROD',
    hostLabel: null,
    appVersion: '1.42.0',
    lastSeenAt: '2026-12-18T10:02:00',
    connectionState: 'CONNECTED',
    modules: [{ code: 'BILLING', enabled: true, mode: 'FULL', version: 3 }],
    pendingChanges: [],
    ...overrides,
  };
}

function listInstitutesFilteredByEnvironment(institutes) {
  return http.get(INSTITUTES_URL, ({ request }) => {
    const environment = new URL(request.url).searchParams.get('environment');
    return HttpResponse.json(institutes.filter((item) => !environment || item.environment === environment));
  });
}

function renderPage() {
  return renderWithProviders(
    <Routes>
      <Route path="/platform_admin/institutos" element={<Institutos />} />
      <Route path="/platform_admin/institutos/:instituteId" element={<p>Detalle abierto</p>} />
    </Routes>,
    { route: '/platform_admin/institutos' },
  );
}

describe('Institutos', () => {
  beforeEach(() => {
    resetCircuits();
    setRetrySleep(async () => {});
  });

  it('listsInstitutesWithConnectionStateAndPendingChanges', async () => {
    server.use(
      http.get(INSTITUTES_URL, () =>
        HttpResponse.json([
          institute(1),
          institute(2, { connectionState: 'OFFLINE', pendingChanges: [{ changeId: 5, code: 'ANALYTICS', enabled: true, requestedAt: '2026-12-18T10:00:00' }] }),
        ]),
      ),
    );
    renderPage();

    expect(await screen.findByRole('heading', { name: 'Institutos' })).toBeInTheDocument();
    expect(await screen.findByText('Instituto 1')).toBeInTheDocument();
    expect(screen.getByText('Conectado')).toBeInTheDocument();
    expect(screen.getAllByText('Sin conexión').length).toBeGreaterThan(0);
    expect(screen.getByText('1 cambio pendiente')).toBeInTheDocument();
    expect(screen.getAllByText('Facturación').length).toBeGreaterThan(0);
  });

  it('showsTheProductionInstitutesByDefaultAndSwitchesToDevelopment', async () => {
    server.use(
      listInstitutesFilteredByEnvironment([
        institute(1),
        institute(3),
        institute(2, { name: 'Instituto Dev', webAddress: 'http://100.120.176.45:8081', environment: 'DEV' }),
      ]),
    );
    const user = userEvent.setup();
    renderPage();

    expect(await screen.findByText('Instituto 1')).toBeInTheDocument();
    expect(screen.getByText('Instituto 3')).toBeInTheDocument();
    expect(screen.queryByText('Instituto Dev')).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Todos/ })).toHaveTextContent(/Todos\s*2/);

    await user.click(screen.getByRole('tab', { name: 'Desarrollo' }));

    expect(await screen.findByText('Instituto Dev')).toBeInTheDocument();
    expect(screen.queryByText('Instituto 1')).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Todos/ })).toHaveTextContent(/Todos\s*1/);
  });

  it('showsTheEmptyStateOfTheSelectedEnvironment', async () => {
    server.use(listInstitutesFilteredByEnvironment([institute(1)]));
    const user = userEvent.setup();
    renderPage();

    await screen.findByText('Instituto 1');
    await user.click(screen.getByRole('tab', { name: 'Desarrollo' }));

    expect(await screen.findByText('Todavía no registraste ningún instituto en desarrollo')).toBeInTheDocument();
  });

  it('showsTheHostLabelNextToTheWebAddress', async () => {
    server.use(listInstitutesFilteredByEnvironment([institute(1, { hostLabel: 'pc-servidor' })]));
    renderPage();

    expect(await screen.findByText(/https:\/\/instituto1\.example\.org · pc-servidor/)).toBeInTheDocument();
  });

  it('filtersByConnectionStateFromTheSegmentedControl', async () => {
    server.use(http.get(INSTITUTES_URL, () => HttpResponse.json([institute(1), institute(2, { connectionState: 'OFFLINE' })])));
    const user = userEvent.setup();
    renderPage();

    await screen.findByText('Instituto 1');
    await user.click(screen.getByRole('button', { name: /Sin conexión/ }));
    expect(screen.queryByText('Instituto 1')).not.toBeInTheDocument();
    expect(screen.getByText('Instituto 2')).toBeInTheDocument();
  });

  it('showsTheEmptyStateWithARegisterAction', async () => {
    server.use(http.get(INSTITUTES_URL, () => HttpResponse.json([])));
    renderPage();

    expect(await screen.findByText('Todavía no registraste ningún instituto en producción')).toBeInTheDocument();
    expect(screen.queryByRole('group', { name: 'Filtrar por estado de conexión' })).not.toBeInTheDocument();
  });

  it('explainsThatThePanelIsNotEnabledWhenTheServerAnswersNotFound', async () => {
    server.use(http.get(INSTITUTES_URL, () => HttpResponse.json({ code: 'NOT_FOUND', retryable: false }, { status: 404 })));
    renderPage();

    expect(await screen.findByText('El panel central no está activado en esta instalación')).toBeInTheDocument();
  });

  it('showsALoadErrorWithRetry', async () => {
    server.use(http.get(INSTITUTES_URL, () => HttpResponse.json({ code: 'INTERNAL_ERROR', retryable: false }, { status: 500 })));
    renderPage();

    expect(await screen.findByText('No pudimos cargar los institutos.')).toBeInTheDocument();
  });

  it('explainsTheEnvironmentAndTheServerFieldsInTheRegistrationDialog', async () => {
    server.use(http.get(INSTITUTES_URL, () => HttpResponse.json([institute(1)])));
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('button', { name: /Registrar instituto/ }));
    const dialog = await screen.findByRole('dialog', { name: 'Registrar instituto' });

    expect(within(dialog).getByLabelText('Ambiente')).toHaveAccessibleDescription(/cada uno tiene su propia credencial/);
    expect(within(dialog).getByLabelText(/Servidor/)).toHaveAccessibleDescription(/comparten máquina/);
  });

  it('registersAnInstituteInProductionByDefaultAndShowsTheCredentialUntilItIsCopied', async () => {
    let body;
    server.use(
      http.get(INSTITUTES_URL, () => HttpResponse.json([institute(1)])),
      http.post(INSTITUTES_URL, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ institute: institute(9, { name: body.name, connectionState: 'NEVER_CONNECTED' }), credential: 'ic_secret_value' }, { status: 201 });
      }),
    );
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('button', { name: /Registrar instituto/ }));
    const dialog = await screen.findByRole('dialog', { name: 'Registrar instituto' });
    expect(within(dialog).getByLabelText('Ambiente')).toHaveValue('PROD');
    await user.click(within(dialog).getByRole('button', { name: 'Registrar' }));
    expect(within(dialog).getByText('Ingresá el nombre del instituto.')).toBeInTheDocument();
    expect(within(dialog).getByText('Ingresá una dirección que empiece con http:// o https://')).toBeInTheDocument();

    expect(within(dialog).getByText('Ingresá el nombre.')).toBeInTheDocument();
    await user.type(within(dialog).getByLabelText('Nombre del instituto'), 'Instituto Nuevo');
    await user.type(within(dialog).getByLabelText('Dirección web'), 'https://nuevo.example.org');
    await user.type(within(dialog).getByLabelText('Nombre', { exact: true }), 'Ana');
    await user.type(within(dialog).getByLabelText('Apellido'), 'Paz');
    await user.type(within(dialog).getByLabelText('Mail'), 'ana@example.org');
    await user.type(within(dialog).getByLabelText('Número de documento'), '30111222');
    await user.click(within(dialog).getByRole('button', { name: 'Registrar' }));

    const credentialDialog = await screen.findByRole('dialog', { name: 'Instituto registrado' });
    expect(body).toEqual({
      name: 'Instituto Nuevo',
      webAddress: 'https://nuevo.example.org',
      environment: 'PROD',
      firstAdmin: { firstName: 'Ana', lastName: 'Paz', email: 'ana@example.org', documentType: 'DNI', documentNumber: '30111222' },
    });
    expect(within(credentialDialog).getByTestId('institute-credential')).toHaveTextContent('ic_secret_value');
    const done = within(credentialDialog).getByRole('button', { name: 'Ya la copié' });
    expect(done).toBeDisabled();
    await user.keyboard('{Escape}');
    expect(screen.getByRole('dialog', { name: 'Instituto registrado' })).toBeInTheDocument();
    Object.defineProperty(navigator, 'clipboard', { value: { writeText: async () => {} }, configurable: true });
    await user.click(within(credentialDialog).getByRole('button', { name: 'Copiar' }));
    await waitFor(() => expect(done).toBeEnabled());
    await user.click(done);
    expect(screen.queryByRole('dialog', { name: 'Instituto registrado' })).not.toBeInTheDocument();
  });

  it('registersADevelopmentInstituteWithItsHttpAddressAndServer', async () => {
    let body;
    server.use(
      http.get(INSTITUTES_URL, () => HttpResponse.json([])),
      http.post(INSTITUTES_URL, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ institute: institute(9, { name: body.name, environment: body.environment }), credential: 'ic_secret_value' }, { status: 201 });
      }),
    );
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('button', { name: /Registrar instituto/ }));
    const dialog = await screen.findByRole('dialog', { name: 'Registrar instituto' });
    await user.type(within(dialog).getByLabelText('Nombre del instituto'), 'Instituto Dev');
    await user.selectOptions(within(dialog).getByLabelText('Ambiente'), 'Desarrollo');
    await user.type(within(dialog).getByLabelText('Dirección web'), 'http://100.120.176.45:8081');
    await user.type(within(dialog).getByLabelText(/Servidor/), 'pc-servidor');
    await user.type(within(dialog).getByLabelText('Nombre', { exact: true }), 'Ana');
    await user.type(within(dialog).getByLabelText('Apellido'), 'Paz');
    await user.type(within(dialog).getByLabelText('Mail'), 'ana@example.org');
    await user.type(within(dialog).getByLabelText('Número de documento'), '30111222');
    await user.click(within(dialog).getByRole('button', { name: 'Registrar' }));

    expect(await screen.findByRole('dialog', { name: 'Instituto registrado' })).toBeInTheDocument();
    expect(body).toEqual({
      name: 'Instituto Dev',
      webAddress: 'http://100.120.176.45:8081',
      environment: 'DEV',
      hostLabel: 'pc-servidor',
      firstAdmin: { firstName: 'Ana', lastName: 'Paz', email: 'ana@example.org', documentType: 'DNI', documentNumber: '30111222' },
    });
  });

  it('rejectsAServerLabelWithSpacesWithoutRegistering', async () => {
    let registrations = 0;
    server.use(
      http.get(INSTITUTES_URL, () => HttpResponse.json([])),
      http.post(INSTITUTES_URL, () => {
        registrations += 1;
        return HttpResponse.json({ code: 'UNEXPECTED', retryable: false }, { status: 500 });
      }),
    );
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('button', { name: /Registrar instituto/ }));
    const dialog = await screen.findByRole('dialog', { name: 'Registrar instituto' });
    await user.type(within(dialog).getByLabelText('Nombre del instituto'), 'Instituto Dev');
    await user.type(within(dialog).getByLabelText('Dirección web'), 'http://100.120.176.45:8081');
    await user.type(within(dialog).getByLabelText(/Servidor/), 'pc servidor');
    await user.click(within(dialog).getByRole('button', { name: 'Registrar' }));

    expect(await within(dialog).findByText('El servidor solo puede tener letras, números, puntos, guiones y guiones bajos.')).toBeInTheDocument();
    expect(registrations).toBe(0);
    expect(screen.queryByRole('dialog', { name: 'Instituto registrado' })).not.toBeInTheDocument();
  });

  it('showsTheServerMessageWhenTheNameIsAlreadyRegisteredInTheEnvironment', async () => {
    server.use(
      http.get(INSTITUTES_URL, () => HttpResponse.json([institute(1)])),
      http.post(INSTITUTES_URL, () => HttpResponse.json({ code: 'INSTITUTE_ALREADY_REGISTERED', retryable: false }, { status: 409 })),
    );
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('button', { name: /Registrar instituto/ }));
    const dialog = await screen.findByRole('dialog', { name: 'Registrar instituto' });
    await user.type(within(dialog).getByLabelText('Nombre del instituto'), 'Instituto 1');
    await user.type(within(dialog).getByLabelText('Dirección web'), 'https://otro.example.org');
    await user.type(within(dialog).getByLabelText('Nombre', { exact: true }), 'Ana');
    await user.type(within(dialog).getByLabelText('Apellido'), 'Paz');
    await user.type(within(dialog).getByLabelText('Mail'), 'ana@example.org');
    await user.type(within(dialog).getByLabelText('Número de documento'), '30111222');
    await user.click(within(dialog).getByRole('button', { name: 'Registrar' }));

    expect(await within(dialog).findByText('Ya hay un instituto con ese nombre en este ambiente.')).toBeInTheDocument();
  });

  it('opensTheDetailWhenARowIsClicked', async () => {
    server.use(http.get(INSTITUTES_URL, () => HttpResponse.json([institute(1)])));
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByText('Instituto 1'));
    expect(await screen.findByText('Detalle abierto')).toBeInTheDocument();
  });
});
