import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { GoogleOAuthProvider } from '@react-oauth/google';
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { personResponse } from '@/test/mocks/handlers';
import { AuthProvider, useAuth } from '@/context/AuthContext';
import { RelockGate } from '@/features/identity/components/relock/RelockGate';
import { apiFetch, releaseHeldRequests, setAccessToken } from '@/api/client';

const API = 'http://localhost:8080';
const PROFILE = personResponse({ nombre: 'Ana', apellido: 'Paz', roles: ['DIRECTOR'] });
const LOCKED_TITLE = 'Confirmá que sos vos para seguir';

let calls;

function mockSession({ relockEnabled = true, refreshStatus = 200 } = {}) {
  calls = [];
  server.use(
    http.post(`${API}/auth/refresh`, () => {
      calls.push('refresh');
      return refreshStatus === 200
        ? HttpResponse.json({ accessToken: 'token', expiresIn: 900, relockEnabled })
        : HttpResponse.json(errorBody('SESSION_LOCKED'), { status: refreshStatus });
    }),
    http.post(`${API}/auth/lock`, () => {
      calls.push('lock');
      return new HttpResponse(null, { status: 204 });
    }),
    http.post(`${API}/auth/unlock`, async ({ request }) => {
      const body = await request.json();
      calls.push('unlock');
      return body.password === 'Correcta123'
        ? HttpResponse.json({ accessToken: 'token2', expiresIn: 900, relockEnabled: true })
        : HttpResponse.json(errorBody('INVALID_CREDENTIALS'), { status: 401 });
    }),
    http.get(`${API}/me`, () => {
      calls.push('me');
      return HttpResponse.json(PROFILE);
    }),
  );
}

function App() {
  const { usuario, cargando } = useAuth();
  if (cargando) return <p>cargando</p>;
  return (
    <div>
      <p>{usuario ? 'shell' : 'anonymous'}</p>
      <input aria-label="borrador" />
    </div>
  );
}

function renderApp() {
  return render(
    <GoogleOAuthProvider clientId="test-client-id">
      <AuthProvider>
        <RelockGate>
          <App />
        </RelockGate>
      </AuthProvider>
    </GoogleOAuthProvider>,
  );
}

function setVisibility(state) {
  Object.defineProperty(document, 'visibilityState', { value: state, configurable: true });
  act(() => {
    document.dispatchEvent(new Event('visibilitychange'));
  });
}

function goToBackgroundFor(milliseconds) {
  const start = Date.now();
  setVisibility('hidden');
  const clock = vi.spyOn(Date, 'now').mockReturnValue(start + milliseconds + 100);
  setVisibility('visible');
  clock.mockRestore();
}

function seedEnrolledSession({ tab = false } = {}) {
  localStorage.setItem('sessionHint', '1');
  localStorage.setItem('relockProfile', JSON.stringify({ name: 'Ana Paz', role: 'DIRECTOR', locked: false }));
  localStorage.setItem('relockSeenAt', JSON.stringify(Date.now()));
  if (tab) sessionStorage.setItem('relockTab', '1');
}

beforeEach(() => {
  localStorage.clear();
  sessionStorage.clear();
  releaseHeldRequests();
  setAccessToken(null);
});

afterEach(() => {
  releaseHeldRequests();
  setVisibility('visible');
  Object.defineProperty(navigator, 'onLine', { value: true, configurable: true });
});

describe('RelockGate', () => {
  it('locksOnColdOpenWithoutMountingTheShellOrAskingForData', async () => {
    seedEnrolledSession();
    mockSession();
    renderApp();

    expect(await screen.findByText(LOCKED_TITLE)).toBeInTheDocument();
    expect(screen.getByText('Ana Paz')).toBeInTheDocument();
    expect(screen.queryByText('shell')).not.toBeInTheDocument();
    expect(screen.queryByText('anonymous')).not.toBeInTheDocument();
    await waitFor(() => expect(calls).toEqual(['lock']));
  });

  it('doesNotLockOnReloadOfTheSameTab', async () => {
    seedEnrolledSession({ tab: true });
    mockSession();
    renderApp();

    expect(await screen.findByText('shell')).toBeInTheDocument();
    expect(screen.queryByText(LOCKED_TITLE)).not.toBeInTheDocument();
  });

  it('neverLocksWhoDidNotActivateThePasskey', async () => {
    localStorage.setItem('sessionHint', '1');
    mockSession({ relockEnabled: false });
    renderApp();
    await screen.findByText('shell');

    goToBackgroundFor(60 * 60 * 1000);

    expect(screen.queryByText(LOCKED_TITLE)).not.toBeInTheDocument();
    expect(calls).not.toContain('lock');
  });

  it('doesNotLockBeforeFiveMinutesInBackground', async () => {
    seedEnrolledSession({ tab: true });
    mockSession();
    renderApp();
    await screen.findByText('shell');

    goToBackgroundFor(4 * 60 * 1000);
    expect(calls).not.toContain('lock');

    expect(screen.queryByText(LOCKED_TITLE)).not.toBeInTheDocument();
  });

  it('locksAfterFiveMinutesKeepingTheFormAndRestoresItOnUnlock', async () => {
    const user = userEvent.setup();
    seedEnrolledSession({ tab: true });
    mockSession();
    renderApp();
    await screen.findByText('shell');
    await user.type(screen.getByLabelText('borrador'), 'sin guardar');

    goToBackgroundFor(5 * 60 * 1000);
    await screen.findByText(LOCKED_TITLE);
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' });
    expect(screen.getByText(LOCKED_TITLE)).toBeInTheDocument();
    await waitFor(() => expect(calls).toContain('lock'));

    await user.type(screen.getByLabelText('Contraseña'), 'Correcta123');
    await user.click(screen.getByRole('button', { name: 'Desbloquear' }));

    await waitFor(() => expect(screen.queryByText(LOCKED_TITLE)).not.toBeInTheDocument());
    expect(screen.getByLabelText('borrador')).toHaveValue('sin guardar');
  });

  it('holdsDataRequestsWhileLocked', async () => {
    seedEnrolledSession({ tab: true });
    mockSession();
    let served = 0;
    server.use(http.get(`${API}/institutions`, () => {
      served += 1;
      return HttpResponse.json([]);
    }));
    renderApp();
    await screen.findByText('shell');
    goToBackgroundFor(5 * 60 * 1000);
    await screen.findByText(LOCKED_TITLE);

    apiFetch('/institutions').catch(() => {});
    await new Promise((resolve) => setTimeout(resolve, 50));

    expect(served).toBe(0);
  });

  it('staysLockedOnWrongPassword', async () => {
    const user = userEvent.setup();
    seedEnrolledSession();
    mockSession();
    renderApp();

    await user.type(await screen.findByLabelText('Contraseña'), 'mala');
    await user.click(screen.getByRole('button', { name: 'Desbloquear' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('La contraseña no es correcta.');
    expect(screen.queryByText('shell')).not.toBeInTheDocument();
    expect(calls).not.toContain('me');
  });

  it('locksWhenTheServerAnswersSessionLocked', async () => {
    seedEnrolledSession({ tab: true });
    mockSession({ refreshStatus: 423 });
    renderApp();

    expect(await screen.findByText(LOCKED_TITLE)).toBeInTheDocument();
    expect(screen.queryByText('shell')).not.toBeInTheDocument();
  });

  it('asksForConnectionWhenOfflineWithoutPasskeyAndConfirmsBeforeSigningOut', async () => {
    const user = userEvent.setup();
    Object.defineProperty(navigator, 'onLine', { value: false, configurable: true });
    seedEnrolledSession();
    mockSession();
    renderApp();

    await user.click(await screen.findByRole('button', { name: 'Reintentar' }));
    expect(screen.getByRole('alert')).toHaveTextContent('Seguís sin conexión.');

    await user.click(screen.getByRole('button', { name: 'Cerrar sesión' }));
    expect(screen.getByText('Vas a necesitar conexión para volver a entrar.')).toBeInTheDocument();
    expect(screen.queryByText('anonymous')).not.toBeInTheDocument();
  });

  it('leavesTheLockedScreenOnlyAsAnonymousWhenSigningOut', async () => {
    const user = userEvent.setup();
    seedEnrolledSession();
    mockSession();
    renderApp();

    await user.click(await screen.findByRole('button', { name: 'Cerrar sesión' }));

    expect(await screen.findByText('anonymous')).toBeInTheDocument();
    expect(localStorage.getItem('relockProfile')).toBeNull();
  });

  it('locksWhenADataRequestFindsTheSessionLockedAndKeepsTheScreen', async () => {
    seedEnrolledSession({ tab: true });
    mockSession();
    renderApp();
    await screen.findByText('shell');
    server.use(
      http.get(`${API}/institutions`, () => new HttpResponse(null, { status: 401 })),
      http.post(`${API}/auth/refresh`, () => HttpResponse.json(errorBody('SESSION_LOCKED'), { status: 423 })),
    );

    apiFetch('/institutions').catch(() => {});

    expect(await screen.findByText(LOCKED_TITLE)).toBeInTheDocument();
    expect(screen.getByLabelText('borrador', { selector: 'input' })).toBeInTheDocument();
  });

  it('locksAndUnlocksTogetherWithAnotherTab', async () => {
    seedEnrolledSession({ tab: true });
    mockSession();
    renderApp();
    await screen.findByText('shell');
    const otherTab = new BroadcastChannel('session-relock');

    otherTab.postMessage('locked');
    expect(await screen.findByText(LOCKED_TITLE)).toBeInTheDocument();
    expect(calls).not.toContain('lock');

    otherTab.postMessage('unlocked');
    await waitFor(() => expect(screen.queryByText(LOCKED_TITLE)).not.toBeInTheDocument());
    expect(calls).not.toContain('unlock');
    otherTab.close();
  });

  it('unlocksOfflineWithTheDevicePasskeyWithoutCallingTheServer', async () => {
    const user = userEvent.setup();
    Object.defineProperty(navigator, 'onLine', { value: false, configurable: true });
    vi.stubGlobal('isSecureContext', true);
    vi.stubGlobal('PublicKeyCredential', class {});
    const get = vi.fn().mockResolvedValue({
      id: 'id',
      type: 'public-key',
      rawId: new ArrayBuffer(1),
      response: { clientDataJSON: new ArrayBuffer(1), authenticatorData: new ArrayBuffer(1), signature: new ArrayBuffer(1) },
    });
    Object.defineProperty(navigator, 'credentials', { value: { get }, configurable: true });
    localStorage.setItem('passkeyDevice', JSON.stringify({ passkeyId: 1 }));
    seedEnrolledSession();
    mockSession();
    renderApp();

    await user.click(await screen.findByRole('button', { name: 'Desbloquear con huella o rostro' }));

    await waitFor(() => expect(screen.queryByText(LOCKED_TITLE)).not.toBeInTheDocument());
    expect(get.mock.calls[0][0].publicKey.userVerification).toBe('required');
    expect(calls).not.toContain('unlock');
    vi.unstubAllGlobals();
  });

  it('keepsTheDevicePasskeyWhenALockedAccountTriesToUnlockWithIt', async () => {
    const user = userEvent.setup();
    vi.stubGlobal('isSecureContext', true);
    vi.stubGlobal('PublicKeyCredential', class {});
    const get = vi.fn().mockResolvedValue({
      id: 'id',
      type: 'public-key',
      rawId: new ArrayBuffer(1),
      response: { clientDataJSON: new ArrayBuffer(1), authenticatorData: new ArrayBuffer(1), signature: new ArrayBuffer(1) },
    });
    Object.defineProperty(navigator, 'credentials', { value: { get }, configurable: true });
    localStorage.setItem('passkeyDevice', JSON.stringify({ passkeyId: 1 }));
    seedEnrolledSession();
    mockSession();
    server.use(
      http.post(`${API}/auth/passkey/login/options`, () => HttpResponse.json({ challengeId: 'c', publicKey: { challenge: 'AAAA' } })),
      http.post(`${API}/auth/unlock`, () => HttpResponse.json(errorBody('INVALID_CREDENTIALS'), { status: 401 })),
    );
    renderApp();

    await user.click(await screen.findByRole('button', { name: 'Desbloquear con huella o rostro' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('La cuenta está bloqueada por intentos fallidos.');
    expect(localStorage.getItem('passkeyDevice')).not.toBeNull();
    vi.unstubAllGlobals();
  });
});
