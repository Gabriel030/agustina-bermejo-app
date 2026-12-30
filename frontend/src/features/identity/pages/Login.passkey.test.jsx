import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { GoogleOAuthProvider } from '@react-oauth/google';
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { AuthProvider } from '@/context/AuthContext';
import { Login } from '@/features/identity/pages/Login';
import { isPasskeyDevice, markPasskeyDevice } from '@/lib/passkeyDevice';

const API = 'http://localhost:8080';

function CurrentLocation() {
  const location = useLocation();
  return <div data-testid="current-location">{location.pathname}</div>;
}

function renderLogin() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
    <GoogleOAuthProvider clientId="test-client-id">
      <MemoryRouter initialEntries={['/login']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<Login />} />
            <Route path="*" element={<CurrentLocation />} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    </GoogleOAuthProvider>
    </QueryClientProvider>,
  );
}

function assertion() {
  return {
    id: 'abc',
    rawId: new Uint8Array([1, 2]).buffer,
    type: 'public-key',
    getClientExtensionResults: () => ({}),
    response: {
      clientDataJSON: new Uint8Array([3]).buffer,
      authenticatorData: new Uint8Array([4]).buffer,
      signature: new Uint8Array([5]).buffer,
      userHandle: new Uint8Array([6]).buffer,
    },
  };
}

function stubBrowser({ secure = true, supported = true, conditional = false, get = vi.fn().mockResolvedValue(assertion()) } = {}) {
  vi.stubGlobal('isSecureContext', secure);
  if (supported) {
    const PublicKeyCredential = function PublicKeyCredential() {};
    PublicKeyCredential.isConditionalMediationAvailable = vi.fn().mockResolvedValue(conditional);
    vi.stubGlobal('PublicKeyCredential', PublicKeyCredential);
  } else {
    vi.stubGlobal('PublicKeyCredential', undefined);
  }
  Object.defineProperty(navigator, 'credentials', { value: { get }, configurable: true });
  return get;
}

function serveLogin({ available = true, verify } = {}) {
  const calls = { verify: [] };
  server.use(
    http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available })),
    http.post(`${API}/auth/passkey/login/options`, () => HttpResponse.json({ challengeId: 'c1', publicKey: { challenge: 'AQID', rpId: 'example.edu.ar', userVerification: 'required' } })),
    http.post(`${API}/auth/passkey/login/verify`, async ({ request }) => {
      calls.verify.push(await request.json());
      return verify ? verify() : HttpResponse.json({ accessToken: 'access-passkey', expiresIn: 900 });
    }),
  );
  return calls;
}

beforeEach(() => {
  stubBrowser();
  markPasskeyDevice(7);
});
afterEach(() => {
  localStorage.clear();
  vi.unstubAllGlobals();
});

describe('Login with passkey', () => {
  it('hidesTheButtonOutsideASecureContext', async () => {
    stubBrowser({ secure: false });
    serveLogin();
    renderLogin();
    await screen.findByRole('button', { name: 'Ingresar' });
    expect(screen.queryByRole('button', { name: 'Ingresar con huella o rostro' })).not.toBeInTheDocument();
  });

  it('hidesTheButtonWhenTheBrowserHasNoWebAuthn', async () => {
    stubBrowser({ supported: false });
    serveLogin();
    renderLogin();
    await screen.findByRole('button', { name: 'Ingresar' });
    expect(screen.queryByRole('button', { name: 'Ingresar con huella o rostro' })).not.toBeInTheDocument();
  });

  it('hidesTheButtonWhenTheServerHasPasskeysOff', async () => {
    serveLogin({ available: false });
    renderLogin();
    await screen.findByRole('button', { name: 'Ingresar' });
    await new Promise((resolve) => setTimeout(resolve, 50));
    expect(screen.queryByRole('button', { name: 'Ingresar con huella o rostro' })).not.toBeInTheDocument();
  });

  it('marksTheUsernameFieldForConditionalAutofill', async () => {
    serveLogin();
    renderLogin();
    expect(screen.getByPlaceholderText('DNI o email')).toHaveAttribute('autocomplete', 'username webauthn');
  });

  it('signsInWithTheButtonAndSendsTheAssertion', async () => {
    const get = stubBrowser();
    const calls = serveLogin();
    const user = userEvent.setup();
    renderLogin();

    await user.click(await screen.findByRole('button', { name: 'Ingresar con huella o rostro' }));

    expect(await screen.findByTestId('current-location')).toBeInTheDocument();
    expect(get).toHaveBeenCalledTimes(1);
    expect(get.mock.calls[0][0].publicKey.challenge).toBeInstanceOf(ArrayBuffer);
    expect(calls.verify[0]).toMatchObject({
      challengeId: 'c1',
      credential: { id: 'abc', rawId: 'AQI', response: { clientDataJSON: 'Aw', authenticatorData: 'BA', signature: 'BQ', userHandle: 'Bg' } },
    });
  });

  it('showsTheNeutralNoticeWhenTheDialogIsCancelled', async () => {
    stubBrowser({ get: vi.fn().mockRejectedValue(new DOMException('cancelled', 'NotAllowedError')) });
    serveLogin();
    const user = userEvent.setup();
    renderLogin();

    await user.click(await screen.findByRole('button', { name: 'Ingresar con huella o rostro' }));

    const notice = await screen.findByText('Cancelaste el ingreso con huella o rostro. Podés reintentar o usar tu contraseña.');
    expect(notice.closest('[role="status"]')).not.toBeNull();
    expect(screen.queryByText('Usuario o contraseña incorrectos.')).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar con huella o rostro' })).toBeEnabled();
  });

  it.each([
    ['INVALID_PASSKEY', 401, 'Este dispositivo no tiene activado el ingreso con huella o rostro. Ingresá con tu contraseña y activalo en Mi perfil.'],
    ['PASSKEY_PASSWORD_REQUIRED', 401, 'Por seguridad, ingresá con tu contraseña.'],
    ['RATE_LIMIT_EXCEEDED', 429, 'Demasiados intentos. Esperá un momento antes de reintentar.'],
  ])('showsTheMessageOf%s', async (code, status, message) => {
    serveLogin({ verify: () => HttpResponse.json(errorBody(code, { retryable: status === 429 }), { status }) });
    const user = userEvent.setup();
    renderLogin();

    await user.click(await screen.findByRole('button', { name: 'Ingresar con huella o rostro' }));

    expect(await screen.findByText(message)).toBeInTheDocument();
    expect(screen.queryByText('Usuario o contraseña incorrectos.')).not.toBeInTheDocument();
  });

  it('continuesWithTheCodeStepWhenTheServerAsksForMfa', async () => {
    serveLogin({ verify: () => HttpResponse.json({ challenge: 'challenge-1', enrollmentRequired: false, expiresIn: 300 }, { status: 202 }) });
    const user = userEvent.setup();
    renderLogin();

    await user.click(await screen.findByRole('button', { name: 'Ingresar con huella o rostro' }));

    expect(await screen.findByRole('heading', { name: 'Verificá que sos vos' })).toBeInTheDocument();
  });

  it('startsTheConditionalRequestAndAbortsItWhenThePasswordFormIsSubmitted', async () => {
    const get = vi.fn().mockImplementation(
      (options) =>
        new Promise((_, reject) => {
          options.signal.addEventListener('abort', () => reject(new DOMException('aborted', 'AbortError')));
        }),
    );
    stubBrowser({ conditional: true, get });
    serveLogin();
    server.use(http.post(`${API}/auth/login`, () => HttpResponse.json(errorBody('INVALID_CREDENTIALS'), { status: 401 })));
    const user = userEvent.setup();
    renderLogin();

    await waitFor(() => expect(get).toHaveBeenCalledTimes(1));
    expect(get.mock.calls[0][0].mediation).toBe('conditional');
    await user.type(screen.getByPlaceholderText('DNI o email'), 'prueba.login');
    await user.type(screen.getByPlaceholderText('••••••••'), 'Test1234');
    await user.click(screen.getByRole('button', { name: 'Ingresar' }));

    expect(get.mock.calls[0][0].signal.aborted).toBe(true);
    expect(await screen.findByText('Usuario o contraseña incorrectos.')).toBeInTheDocument();
  });

  it('doesNotShowAnErrorWhenTheConditionalRequestIsDismissed', async () => {
    stubBrowser({ conditional: true, get: vi.fn().mockRejectedValue(new DOMException('dismissed', 'NotAllowedError')) });
    serveLogin();
    renderLogin();

    await screen.findByRole('button', { name: 'Ingresar con huella o rostro' });
    await new Promise((resolve) => setTimeout(resolve, 50));
    expect(screen.queryByText(/Cancelaste el ingreso/)).not.toBeInTheDocument();
  });

  it('hidesTheButtonOnADeviceThatNeverActivatedIt', async () => {
    localStorage.clear();
    serveLogin();
    renderLogin();
    await screen.findByRole('button', { name: 'Ingresar' });
    await new Promise((resolve) => setTimeout(resolve, 50));
    expect(screen.queryByRole('button', { name: 'Ingresar con huella o rostro' })).not.toBeInTheDocument();
  });

  it('offersBiometricsFirstOnARememberedTouchDevice', async () => {
    vi.stubGlobal('matchMedia', (query) => ({ matches: query === '(pointer: coarse)', addEventListener() {}, removeEventListener() {} }));
    serveLogin();
    const user = userEvent.setup();
    renderLogin();

    await user.click(await screen.findByRole('button', { name: 'Ingresar con contraseña' }));

    expect(screen.getByPlaceholderText('DNI o email')).toBeInTheDocument();
  });

  it('forgetsTheDeviceWhenTheServerRejectsThePasskey', async () => {
    serveLogin({ verify: () => HttpResponse.json(errorBody('INVALID_PASSKEY'), { status: 401 }) });
    const user = userEvent.setup();
    renderLogin();

    await user.click(await screen.findByRole('button', { name: 'Ingresar con huella o rostro' }));

    await waitFor(() => expect(isPasskeyDevice()).toBe(false));
    expect(screen.queryByRole('button', { name: 'Ingresar con huella o rostro' })).not.toBeInTheDocument();
  });
});

describe('Passkey offer during login', () => {
  async function signInWithPassword() {
    localStorage.clear();
    serveLogin();
    server.use(http.post(`${API}/auth/login`, () => HttpResponse.json({ accessToken: 'access-password', expiresIn: 900 })));
    const user = userEvent.setup();
    renderLogin();
    await waitFor(() => expect(screen.getByPlaceholderText('DNI o email')).toBeInTheDocument());
    await new Promise((resolve) => setTimeout(resolve, 50));
    await user.type(screen.getByPlaceholderText('DNI o email'), 'prueba.login');
    await user.type(screen.getByPlaceholderText('••••••••'), 'Test1234');
    await user.click(screen.getByRole('button', { name: 'Ingresar' }));
    await screen.findByRole('button', { name: 'Activar huella' });
    return user;
  }

  it('holdsTheNavigationWhileTheOfferIsOpen', async () => {
    await signInWithPassword();
    expect(screen.queryByTestId('current-location')).not.toBeInTheDocument();
  });

  it('snoozesAndContinuesWithNotNow', async () => {
    const user = await signInWithPassword();
    await user.click(screen.getByRole('button', { name: 'Ahora no' }));
    expect(await screen.findByTestId('current-location')).toBeInTheDocument();
    expect(JSON.parse(localStorage.getItem('passkeyOffer')).until).toBeGreaterThan(Date.now());
  });

  it('neverAsksAgainOnThisDevice', async () => {
    const user = await signInWithPassword();
    await user.click(screen.getByRole('button', { name: 'No volver a preguntar en este equipo' }));
    expect(await screen.findByTestId('current-location')).toBeInTheDocument();
    expect(JSON.parse(localStorage.getItem('passkeyOffer'))).toEqual({ never: true });
  });

  it('activatesWithTheTypedPasswordAndContinues', async () => {
    const create = vi.fn().mockResolvedValue({
      id: 'abc',
      rawId: new Uint8Array([1]).buffer,
      type: 'public-key',
      getClientExtensionResults: () => ({}),
      response: { clientDataJSON: new Uint8Array([2]).buffer, attestationObject: new Uint8Array([3]).buffer },
    });
    let sentPassword;
    const user = await signInWithPassword();
    Object.defineProperty(navigator, 'credentials', { value: { create }, configurable: true });
    server.use(
      http.post(`${API}/me/passkeys/registration/options`, async ({ request }) => {
        sentPassword = (await request.json()).currentPassword;
        return HttpResponse.json({ challengeId: 'r1', publicKey: { challenge: 'AQID', user: { id: 'AQ', name: 'a', displayName: 'A' } } });
      }),
      http.post(`${API}/me/passkeys/registration/verify`, () =>
        HttpResponse.json({ id: 9, deviceName: 'Navegador', deviceKind: 'PHONE', createdAt: '2026-12-28T10:00:00', lastUsedAt: null, suspect: false }, { status: 201 })),
    );

    await user.click(screen.getByRole('button', { name: 'Activar huella' }));

    expect(await screen.findByTestId('current-location')).toBeInTheDocument();
    expect(sentPassword).toBe('Test1234');
    expect(isPasskeyDevice()).toBe(true);
  });
});
