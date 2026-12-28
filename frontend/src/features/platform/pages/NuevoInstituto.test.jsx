import { beforeEach, describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { resetCircuits, setRetrySleep } from '@/api/client';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { instituteHealthStatus } from '@/test/fixtures/platformInstanceReport';
import { NuevoInstituto } from './NuevoInstituto';

const API = 'http://localhost:8080';
const INSTITUTES_URL = `${API}/platform/institutes`;

function institute(id, overrides = {}) {
  return {
    id,
    name: `Instituto ${id}`,
    webAddress: `https://instituto${id}.example.org`,
    environment: 'PROD',
    hostLabel: null,
    appVersion: null,
    lastSeenAt: null,
    connectionState: 'NEVER_CONNECTED',
    health: instituteHealthStatus('NEVER'),
    lastReportAt: null,
    modules: [],
    pendingChanges: [],
    ...overrides,
  };
}

function renderPage() {
  return renderWithProviders(
    <Routes>
      <Route path="/platform_admin/institutos/nuevo" element={<NuevoInstituto />} />
      <Route path="/platform_admin/institutos" element={<p>Listado de institutos</p>} />
    </Routes>,
    { route: '/platform_admin/institutos/nuevo' },
  );
}

const PNG = (name) => new File(['x'], name, { type: 'image/png' });

async function fillInstitute(user, { name = 'Instituto Nuevo', web = 'https://nuevo.example.org' } = {}) {
  await user.type(screen.getByLabelText('Nombre del instituto'), name);
  await user.type(screen.getByLabelText('Dirección web'), web);
}

async function fillAdmin(user) {
  await user.type(screen.getByLabelText('Nombre', { exact: true }), 'Ana');
  await user.type(screen.getByLabelText('Apellido'), 'Paz');
  await user.type(screen.getByLabelText('Mail'), 'ana@example.org');
  await user.type(screen.getByLabelText('Número de documento'), '30111222');
}

async function chooseLogos(user) {
  await user.upload(screen.getByLabelText('Logo principal'), PNG('light.png'));
  await user.upload(screen.getByLabelText('Ícono de la app'), PNG('icon.png'));
}

describe('NuevoInstituto', () => {
  beforeEach(() => {
    resetCircuits();
    setRetrySleep(async () => {});
    globalThis.URL.createObjectURL = () => 'blob:preview';
    globalThis.URL.revokeObjectURL = () => {};
  });

  it('explainsTheEnvironmentAndTheServerFields', async () => {
    renderPage();

    expect(await screen.findByLabelText('Ambiente')).toHaveAccessibleDescription(/cada uno tiene su propia credencial/);
    expect(screen.getByLabelText(/Servidor/)).toHaveAccessibleDescription(/comparten máquina/);
  });

  it('listsWhatIsMissingInTheBottomBarUntilTheRequiredLogosAreChosen', async () => {
    const user = userEvent.setup();
    renderPage();

    expect(await screen.findByText('Para crear falta: logo principal, ícono de la app')).toBeInTheDocument();
    await chooseLogos(user);
    expect(screen.getByText('Listo para crear')).toBeInTheDocument();
  });

  it('showsTheFieldErrorsAndRegistersNothingWhenTheFormIsEmpty', async () => {
    let registrations = 0;
    server.use(
      http.post(INSTITUTES_URL, () => {
        registrations += 1;
        return HttpResponse.json({ code: 'UNEXPECTED', retryable: false }, { status: 500 });
      }),
    );
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('button', { name: 'Registrar instituto' }));

    expect(screen.getByText('Ingresá el nombre del instituto.')).toBeInTheDocument();
    expect(screen.getByText('Ingresá una dirección que empiece con http:// o https://')).toBeInTheDocument();
    expect(screen.getByText('Ingresá el nombre.')).toBeInTheDocument();
    expect(screen.getAllByText('Elegí un archivo.')).toHaveLength(2);
    expect(registrations).toBe(0);
  });

  it('rejectsAServerLabelWithSpacesWithoutRegistering', async () => {
    let registrations = 0;
    server.use(
      http.post(INSTITUTES_URL, () => {
        registrations += 1;
        return HttpResponse.json({ code: 'UNEXPECTED', retryable: false }, { status: 500 });
      }),
    );
    const user = userEvent.setup();
    renderPage();

    await fillInstitute(user, { web: 'http://100.120.176.45:8081' });
    await user.type(screen.getByLabelText(/Servidor/), 'pc servidor');
    await fillAdmin(user);
    await chooseLogos(user);
    await user.click(screen.getByRole('button', { name: 'Registrar instituto' }));

    expect(await screen.findByText('El servidor solo puede tener letras, números, puntos, guiones y guiones bajos.')).toBeInTheDocument();
    expect(registrations).toBe(0);
  });

  it('rejectsALogoWithAnUnsupportedType', async () => {
    const user = userEvent.setup({ applyAccept: false });
    renderPage();

    await user.upload(await screen.findByLabelText('Ícono de la app'), new File(['x'], 'icon.gif', { type: 'image/gif' }));

    expect(await screen.findByText('El ícono tiene que ser un PNG.')).toBeInTheDocument();
  });

  it('registersTheInstituteUploadsTheLogosAndShowsTheCredentialUntilItIsCopied', async () => {
    let body;
    const uploaded = [];
    server.use(
      http.post(INSTITUTES_URL, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ institute: institute(9, { name: body.name }), credential: 'ic_secret_value' }, { status: 201 });
      }),
      http.put(`${INSTITUTES_URL}/9/branding/:kind`, ({ params }) => {
        uploaded.push(params.kind);
        return HttpResponse.json({ commandId: 1 }, { status: 202 });
      }),
    );
    const user = userEvent.setup();
    renderPage();

    expect(screen.getByLabelText('Ambiente')).toHaveValue('PROD');
    await fillInstitute(user);
    await fillAdmin(user);
    await chooseLogos(user);
    await user.click(screen.getByRole('button', { name: 'Registrar instituto' }));

    const credentialDialog = await screen.findByRole('dialog', { name: 'Instituto registrado' });
    expect(body).toEqual({
      name: 'Instituto Nuevo',
      webAddress: 'https://nuevo.example.org',
      environment: 'PROD',
      firstAdmin: { firstName: 'Ana', lastName: 'Paz', email: 'ana@example.org', documentType: 'DNI', documentNumber: '30111222' },
    });
    await waitFor(() => expect(uploaded.sort()).toEqual(['ICON', 'LIGHT']));
    expect(within(credentialDialog).getByTestId('institute-credential')).toHaveTextContent('ic_secret_value');
    const done = within(credentialDialog).getByRole('button', { name: 'Ya la copié' });
    expect(done).toBeDisabled();
    Object.defineProperty(navigator, 'clipboard', { value: { writeText: async () => {} }, configurable: true });
    await user.click(within(credentialDialog).getByRole('button', { name: 'Copiar' }));
    await waitFor(() => expect(done).toBeEnabled());
    await user.click(done);
    await user.click(screen.getByRole('button', { name: 'Ir a Institutos' }));

    expect(await screen.findByText('Listado de institutos')).toBeInTheDocument();
  });

  it('registersADevelopmentInstituteWithItsHttpAddressAndServer', async () => {
    let body;
    server.use(
      http.post(INSTITUTES_URL, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ institute: institute(9, { name: body.name, environment: body.environment }), credential: 'ic_secret_value' }, { status: 201 });
      }),
      http.put(`${INSTITUTES_URL}/9/branding/:kind`, () => HttpResponse.json({ commandId: 1 }, { status: 202 })),
    );
    const user = userEvent.setup();
    renderPage();

    await fillInstitute(user, { name: 'Instituto Dev', web: 'http://100.120.176.45:8081' });
    await user.selectOptions(screen.getByLabelText('Ambiente'), 'Desarrollo');
    await user.type(screen.getByLabelText(/Servidor/), 'pc-servidor');
    await fillAdmin(user);
    await chooseLogos(user);
    await user.click(screen.getByRole('button', { name: 'Registrar instituto' }));

    expect(await screen.findByRole('dialog', { name: 'Instituto registrado' })).toBeInTheDocument();
    expect(body).toMatchObject({ name: 'Instituto Dev', webAddress: 'http://100.120.176.45:8081', environment: 'DEV', hostLabel: 'pc-servidor' });
  });

  it('showsTheServerMessageWhenTheNameIsAlreadyRegisteredInTheEnvironment', async () => {
    server.use(http.post(INSTITUTES_URL, () => HttpResponse.json({ code: 'INSTITUTE_ALREADY_REGISTERED', retryable: false }, { status: 409 })));
    const user = userEvent.setup();
    renderPage();

    await fillInstitute(user, { name: 'Instituto 1', web: 'https://otro.example.org' });
    await fillAdmin(user);
    await chooseLogos(user);
    await user.click(screen.getByRole('button', { name: 'Registrar instituto' }));

    expect(await screen.findByText('Ya hay un instituto con ese nombre en este ambiente.')).toBeInTheDocument();
  });

  it('reportsTheLogosThatFailedAndRetriesThemWithoutRegisteringAgain', async () => {
    let registrations = 0;
    let lightAttempts = 0;
    server.use(
      http.post(INSTITUTES_URL, () => {
        registrations += 1;
        return HttpResponse.json({ institute: institute(9), credential: 'ic_secret_value' }, { status: 201 });
      }),
      http.put(`${INSTITUTES_URL}/9/branding/ICON`, () => HttpResponse.json({ commandId: 1 }, { status: 202 })),
      http.put(`${INSTITUTES_URL}/9/branding/LIGHT`, () => {
        lightAttempts += 1;
        return lightAttempts === 1 ? HttpResponse.json({ code: 'INVALID_IMAGE', retryable: false }, { status: 400 }) : HttpResponse.json({ commandId: 1 }, { status: 202 });
      }),
    );
    const user = userEvent.setup();
    renderPage();

    await fillInstitute(user);
    await fillAdmin(user);
    await chooseLogos(user);
    await user.click(screen.getByRole('button', { name: 'Registrar instituto' }));

    expect(await screen.findByText('Instituto registrado, pero faltan logos')).toBeInTheDocument();
    expect(screen.getByText(/No pudimos enviar: logo principal/)).toBeInTheDocument();
    Object.defineProperty(navigator, 'clipboard', { value: { writeText: async () => {} }, configurable: true });
    await user.click(screen.getByRole('button', { name: 'Copiar' }));
    await user.click(await screen.findByRole('button', { name: 'Ya la copié' }));
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    await user.click(screen.getByRole('button', { name: 'Reintentar el envío de logos' }));

    expect(await screen.findByText('El ADMIN se crea cuando el servidor del instituto se conecte', { exact: false })).toBeInTheDocument();
    expect(registrations).toBe(1);
  });
});
