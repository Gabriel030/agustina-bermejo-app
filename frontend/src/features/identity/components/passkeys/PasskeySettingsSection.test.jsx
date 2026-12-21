import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PasskeySettingsSection } from '@/features/identity/components/passkeys/PasskeySettingsSection';

const API = 'http://localhost:8080';

const phone = { id: 101, deviceName: 'Celular de Lucía', deviceKind: 'PHONE', createdAt: '2026-12-12T10:00:00', lastUsedAt: '2026-12-20T08:14:00', suspect: false };
const laptop = { id: 102, deviceName: 'Notebook de casa', deviceKind: 'COMPUTER', createdAt: '2026-12-03T10:00:00', lastUsedAt: null, suspect: false };

function errorBody(code) {
  return { code, requestId: 'req-test-0001', retryable: false, violations: [] };
}

function list(overrides = {}) {
  return { requireMfaCode: false, mfaEnabled: false, mfaRequiredByRole: false, items: [], ...overrides };
}

function serve({ available = true, data = list() } = {}) {
  server.use(
    http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available })),
    http.get(`${API}/me/passkeys`, () => HttpResponse.json(data)),
  );
}

function stubBrowser({ secure = true, create } = {}) {
  vi.stubGlobal('isSecureContext', secure);
  vi.stubGlobal('PublicKeyCredential', function PublicKeyCredential() {});
  Object.defineProperty(navigator, 'credentials', { value: { create: create ?? vi.fn().mockResolvedValue(createdCredential()) }, configurable: true });
}

function createdCredential() {
  return {
    id: 'abc',
    rawId: new Uint8Array([1]).buffer,
    type: 'public-key',
    getClientExtensionResults: () => ({}),
    response: { clientDataJSON: new Uint8Array([2]).buffer, attestationObject: new Uint8Array([3]).buffer, getTransports: () => ['internal'] },
  };
}

function useRegistrationEndpoints({ optionsStatus = 200, verifyStatus = 201, verifyBody } = {}) {
  const calls = { options: [], verify: [] };
  server.use(
    http.post(`${API}/me/passkeys/registration/options`, async ({ request }) => {
      calls.options.push(await request.json());
      if (optionsStatus !== 200) return HttpResponse.json(errorBody(optionsStatus === 400 ? 'INVALID_CURRENT_PASSWORD' : 'PASSWORD_CHANGE_REQUIRED'), { status: optionsStatus });
      return HttpResponse.json({ challengeId: 'c1', publicKey: { challenge: 'AQID', user: { id: 'BAUG', name: 'a', displayName: 'a' }, excludeCredentials: [] } });
    }),
    http.post(`${API}/me/passkeys/registration/verify`, async ({ request }) => {
      calls.verify.push(await request.json());
      if (verifyStatus !== 201) return HttpResponse.json(errorBody(verifyBody), { status: verifyStatus });
      return HttpResponse.json({ ...phone, id: 109, deviceName: calls.verify.at(-1).deviceName }, { status: 201 });
    }),
  );
  return calls;
}

async function openActivation(user) {
  await user.click(await screen.findByRole('button', { name: 'Activar ingreso con huella' }));
  return screen.findByRole('dialog');
}

beforeEach(() => stubBrowser());
afterEach(() => vi.unstubAllGlobals());

describe('PasskeySettingsSection', () => {
  it('showsWhenThePasskeyExpiresAndThatPasswordLoginRenewsIt', async () => {
    serve({ data: list({ items: [phone], expiresAt: '2099-01-20T10:00:00' }) });
    renderWithProviders(<PasskeySettingsSection />);
    expect(await screen.findByText(/Vence el 20\/01\/2099/)).toBeInTheDocument();
    expect(screen.queryByText(/La huella venció/)).not.toBeInTheDocument();
  });

  it('warnsThatThePasskeyExpiredWhenTheDateHasPassed', async () => {
    serve({ data: list({ items: [phone], expiresAt: '2020-01-20T10:00:00' }) });
    renderWithProviders(<PasskeySettingsSection />);
    expect(await screen.findByText('La huella venció. Ingresá con tu contraseña para volver a usarla.')).toBeInTheDocument();
    expect(screen.queryByText(/Vence el/)).not.toBeInTheDocument();
  });

  it('rendersNothingWhenPasskeysAreNotAvailable', async () => {
    serve({ available: false });
    const { container } = renderWithProviders(<PasskeySettingsSection />);
    await waitFor(() => expect(container).toBeEmptyDOMElement());
  });

  it('showsUnsupportedNoticeAndDisabledButtonOutsideSecureContext', async () => {
    stubBrowser({ secure: false });
    serve();
    renderWithProviders(<PasskeySettingsSection />);
    expect(await screen.findByText(/no permite el ingreso con huella/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Activar ingreso con huella' })).toBeDisabled();
  });

  it('showsEmptyStateAndActivatesADeviceHappyPath', async () => {
    serve();
    const calls = useRegistrationEndpoints();
    const user = userEvent.setup();
    renderWithProviders(<PasskeySettingsSection />);
    expect(await screen.findByText('No activaste ningún dispositivo')).toBeInTheDocument();
    const dialog = await openActivation(user);
    expect(dialog).toHaveAccessibleName('Activar ingreso con huella');
    await user.type(within(dialog).getByLabelText('Contraseña actual'), 'secreta123');
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));
    const nameInput = await screen.findByLabelText('Nombre');
    await user.clear(nameInput);
    await user.type(nameInput, 'Mi celular');
    await user.click(screen.getByRole('button', { name: 'Guardar' }));
    expect(await screen.findByText('Listo, activaste el ingreso con huella en «Mi celular».')).toBeInTheDocument();
    expect(calls.options[0]).toEqual({ currentPassword: 'secreta123' });
    expect(calls.verify[0]).toMatchObject({ challengeId: 'c1', deviceName: 'Mi celular', credential: { id: 'abc', rawId: 'AQ' } });
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('keepsTheDialogOpenWithAMessageWhenThePasswordIsWrong', async () => {
    serve();
    useRegistrationEndpoints({ optionsStatus: 400 });
    const user = userEvent.setup();
    renderWithProviders(<PasskeySettingsSection />);
    const dialog = await openActivation(user);
    await user.type(within(dialog).getByLabelText('Contraseña actual'), 'mala');
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));
    expect(await within(dialog).findByText('La contraseña no es correcta.')).toBeInTheDocument();
    expect(within(dialog).getByLabelText('Contraseña actual')).toHaveValue('');
    expect(navigator.credentials.create).not.toHaveBeenCalled();
  });

  it('showsRateLimitMessageInsideTheDialog', async () => {
    serve();
    server.use(http.post(`${API}/me/passkeys/registration/options`, () => new HttpResponse(null, { status: 429, headers: { 'Retry-After': '30' } })));
    const user = userEvent.setup();
    renderWithProviders(<PasskeySettingsSection />);
    const dialog = await openActivation(user);
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));
    expect(await within(dialog).findByText('Demasiados intentos. Esperá un momento antes de reintentar.')).toBeInTheDocument();
  });

  it('treatsCancellationAsANeutralStatusAndAllowsRetry', async () => {
    const create = vi.fn().mockRejectedValueOnce(Object.assign(new Error('x'), { name: 'NotAllowedError' })).mockResolvedValue(createdCredential());
    stubBrowser({ create });
    serve();
    useRegistrationEndpoints();
    const user = userEvent.setup();
    renderWithProviders(<PasskeySettingsSection />);
    const dialog = await openActivation(user);
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));
    const notice = await screen.findByText('Cancelaste la confirmación. Podés reintentar.');
    expect(notice.closest('[role]')).toHaveAttribute('role', 'status');
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));
    expect(await screen.findByLabelText('Nombre')).toBeInTheDocument();
    expect(create).toHaveBeenCalledTimes(2);
  });

  it('explainsWhenTheDeviceAlreadyHasThePasskey', async () => {
    const create = vi.fn().mockRejectedValue(Object.assign(new Error('x'), { name: 'InvalidStateError' }));
    stubBrowser({ create });
    serve();
    useRegistrationEndpoints();
    const user = userEvent.setup();
    renderWithProviders(<PasskeySettingsSection />);
    const dialog = await openActivation(user);
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));
    expect(await screen.findByText('Este dispositivo ya tiene la huella activada para tu cuenta.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Reintentar' })).not.toBeInTheDocument();
  });

  it('showsNameTakenErrorInsideTheNameStep', async () => {
    serve();
    useRegistrationEndpoints({ verifyStatus: 409, verifyBody: 'PASSKEY_NAME_TAKEN' });
    const user = userEvent.setup();
    renderWithProviders(<PasskeySettingsSection />);
    const dialog = await openActivation(user);
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));
    await user.click(await screen.findByRole('button', { name: 'Guardar' }));
    expect(await screen.findByText('Ya tenés un dispositivo con ese nombre. Elegí otro.')).toBeInTheDocument();
  });

  it('disablesActivationAtTheLimitOfTenDevices', async () => {
    serve({ data: list({ items: Array.from({ length: 10 }, (_, index) => ({ ...phone, id: 200 + index, deviceName: `Equipo ${index}` })) }) });
    renderWithProviders(<PasskeySettingsSection />);
    expect(await screen.findByText(/Llegaste al máximo de 10 dispositivos/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Activar en este dispositivo' })).toBeDisabled();
  });

  it('listsDevicesWithAccessibleRowActions', async () => {
    serve({ data: list({ items: [phone, laptop] }) });
    renderWithProviders(<PasskeySettingsSection />);
    expect(await screen.findByText('Celular de Lucía')).toBeInTheDocument();
    expect(screen.getByText(/Todavía no la usaste/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Renombrar Notebook de casa' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Quitar Notebook de casa' })).toBeInTheDocument();
  });

  it('renamesADevice', async () => {
    serve({ data: list({ items: [phone] }) });
    let body;
    server.use(
      http.patch(`${API}/me/passkeys/101`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ ...phone, deviceName: body.deviceName });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<PasskeySettingsSection />);
    await user.click(await screen.findByRole('button', { name: 'Renombrar Celular de Lucía' }));
    const input = await screen.findByLabelText('Nombre');
    await user.clear(input);
    await user.type(input, 'Celu nuevo');
    await user.click(screen.getByRole('button', { name: 'Guardar' }));
    await waitFor(() => expect(body).toEqual({ deviceName: 'Celu nuevo' }));
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  });

  it('removesADeviceAfterConfirmation', async () => {
    serve({ data: list({ items: [phone, laptop] }) });
    let removed = false;
    server.use(
      http.delete(`${API}/me/passkeys/102`, () => {
        removed = true;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<PasskeySettingsSection />);
    await user.click(await screen.findByRole('button', { name: 'Quitar Notebook de casa' }));
    expect(await screen.findByText('¿Quitar «Notebook de casa»?')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Quitar dispositivo' }));
    expect(await screen.findByText('Quitamos «Notebook de casa». Ya no podés entrar con ese dispositivo.')).toBeInTheDocument();
    expect(removed).toBe(true);
  });

  it('hidesTheTwoStepOptionWhenTwoStepIsOff', async () => {
    serve({ data: list({ items: [phone] }) });
    renderWithProviders(<PasskeySettingsSection />);
    await screen.findByText('Celular de Lucía');
    expect(screen.queryByText(/Pedir también el código/)).not.toBeInTheDocument();
  });

  it('turnsTheTwoStepOptionOnWithoutAskingForPassword', async () => {
    serve({ data: list({ items: [phone], mfaEnabled: true }) });
    let body;
    server.use(
      http.put(`${API}/me/passkeys/settings`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ requireMfaCode: true });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<PasskeySettingsSection />);
    await user.click(await screen.findByRole('switch', { name: /Pedir también el código de dos pasos/ }));
    await waitFor(() => expect(body).toMatchObject({ requireMfaCode: true }));
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('asksForThePasswordBeforeTurningTheTwoStepOptionOff', async () => {
    serve({ data: list({ items: [phone], mfaEnabled: true, requireMfaCode: true }) });
    let body;
    server.use(
      http.put(`${API}/me/passkeys/settings`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ requireMfaCode: false });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<PasskeySettingsSection />);
    await user.click(await screen.findByRole('switch', { name: /Pedir también el código de dos pasos/ }));
    const dialog = await screen.findByRole('dialog');
    expect(body).toBeUndefined();
    await user.type(within(dialog).getByLabelText('Contraseña actual'), 'secreta123');
    await user.click(within(dialog).getByRole('button', { name: 'Confirmar' }));
    await waitFor(() => expect(body).toEqual({ requireMfaCode: false, currentPassword: 'secreta123' }));
  });

  it('keepsTheTwoStepOptionOnAndDisabledWhenTheRoleRequiresIt', async () => {
    serve({ data: list({ items: [phone], mfaEnabled: true, mfaRequiredByRole: true, requireMfaCode: false }) });
    renderWithProviders(<PasskeySettingsSection />);
    const toggle = await screen.findByRole('switch', { name: /Pedir también el código de dos pasos/ });
    expect(toggle).toBeChecked();
    expect(toggle).toBeDisabled();
    expect(screen.getByText(/Tu rol exige el código/)).toBeInTheDocument();
  });

  it('showsTemporaryPasswordStateWhenTheListIsForbidden', async () => {
    server.use(
      http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available: true })),
      http.get(`${API}/me/passkeys`, () => HttpResponse.json(errorBody('PASSWORD_CHANGE_REQUIRED'), { status: 403 })),
    );
    renderWithProviders(<PasskeySettingsSection />);
    expect(await screen.findByText('Primero cambiá tu contraseña temporal. Después vas a poder activar la huella.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Activar ingreso con huella' })).toBeDisabled();
  });

  it('showsTemporaryPasswordStateWhenRegistrationIsRejected', async () => {
    serve();
    useRegistrationEndpoints({ optionsStatus: 403 });
    const user = userEvent.setup();
    renderWithProviders(<PasskeySettingsSection />);
    const dialog = await openActivation(user);
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));
    expect(await screen.findByText('Primero cambiá tu contraseña temporal. Después vas a poder activar la huella.')).toBeInTheDocument();
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  });

  it('showsLoadErrorWithRetry', async () => {
    server.use(
      http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available: true })),
      http.get(`${API}/me/passkeys`, () => new HttpResponse(null, { status: 500 })),
    );
    renderWithProviders(<PasskeySettingsSection />);
    expect(await screen.findByText('No pudimos cargar tus dispositivos')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });
});
