import { describe, expect, it } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom';
import { GoogleOAuthProvider } from '@react-oauth/google';
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { AuthProvider } from '@/context/AuthContext';
import { Login } from '@/features/identity/pages/Login';

const API = 'http://localhost:8080';
const CODES = ['AAAAA-BBBBB', 'CCCCC-DDDDD', 'EEEEE-FFFFF', 'GGGGG-HHHHH', 'JJJJJ-KKKKK', 'LLLLL-MMMMM', 'NNNNN-PPPPP', 'QQQQQ-RRRRR', 'SSSSS-TTTTT', 'UUUUU-VVVVV'];

function CurrentLocation() {
  const location = useLocation();
  return <div data-testid="current-location">{location.pathname}</div>;
}

function renderLogin() {
  return render(
    <GoogleOAuthProvider clientId="test-client-id">
      <MemoryRouter initialEntries={['/login']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<Login />} />
            <Route path="*" element={<CurrentLocation />} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    </GoogleOAuthProvider>,
  );
}

function challengeOnLogin({ enrollmentRequired }) {
  server.use(
    http.post(`${API}/auth/login`, () => HttpResponse.json({ challenge: 'challenge-1', enrollmentRequired, expiresIn: 300 }, { status: 202 })),
  );
}

async function passPassword(user) {
  await user.type(screen.getByPlaceholderText('DNI o email'), 'plataforma');
  await user.type(screen.getByPlaceholderText('••••••••'), 'Test1234');
  await user.click(screen.getByRole('button', { name: /ingresar/i }));
}

describe('MFA at login', () => {
  it('asksForTheAuthenticatorCodeAfterThePasswordAndEntersWithIt', async () => {
    challengeOnLogin({ enrollmentRequired: false });
    server.use(http.post(`${API}/auth/mfa/verify`, () => HttpResponse.json({ accessToken: 'access-mfa', expiresIn: 900 })));
    const user = userEvent.setup();
    renderLogin();

    await passPassword(user);
    expect(await screen.findByRole('heading', { name: 'Verificá que sos vos' })).toBeInTheDocument();
    await user.type(screen.getByLabelText('Código'), '123456');
    await user.click(screen.getByRole('button', { name: 'Verificar' }));

    expect(await screen.findByTestId('current-location')).toBeInTheDocument();
  });

  it('showsTheGenericMessageOnAWrongCodeWithoutRevealingAnythingElse', async () => {
    challengeOnLogin({ enrollmentRequired: false });
    server.use(http.post(`${API}/auth/mfa/verify`, () => HttpResponse.json(errorBody('INVALID_MFA_CODE'), { status: 401 })));
    const user = userEvent.setup();
    renderLogin();

    await passPassword(user);
    await user.type(await screen.findByLabelText('Código'), '000000');
    await user.click(screen.getByRole('button', { name: 'Verificar' }));

    expect(await screen.findByText('No pudimos verificar el código. Revisá el código y la hora de tu teléfono.')).toBeInTheDocument();
  });

  it('showsTheLockCountdownAndDisablesTheForm', async () => {
    challengeOnLogin({ enrollmentRequired: false });
    server.use(
      http.post(`${API}/auth/mfa/verify`, () =>
        HttpResponse.json(errorBody('MFA_TEMPORARILY_LOCKED', { retryable: true }), { status: 429, headers: { 'Retry-After': '272' } }),
      ),
    );
    const user = userEvent.setup();
    renderLogin();

    await passPassword(user);
    await user.type(await screen.findByLabelText('Código'), '000000');
    await user.click(screen.getByRole('button', { name: 'Verificar' }));

    expect(await screen.findByText('04:32')).toBeInTheDocument();
    expect(screen.getByText(/cuenta también los códigos de recuperación/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Verificar' })).toBeDisabled();
  });

  it('goesBackToThePasswordFormWhenTheChallengeExpired', async () => {
    challengeOnLogin({ enrollmentRequired: false });
    server.use(http.post(`${API}/auth/mfa/verify`, () => HttpResponse.json(errorBody('INVALID_MFA_CHALLENGE'), { status: 401 })));
    const user = userEvent.setup();
    renderLogin();

    await passPassword(user);
    await user.type(await screen.findByLabelText('Código'), '123456');
    await user.click(screen.getByRole('button', { name: 'Verificar' }));

    expect(await screen.findByText('La verificación venció. Volvé a ingresar con tu usuario y contraseña.')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Ingresá a tu cuenta' })).toBeInTheDocument();
  });

  it('tellsHowManyRecoveryCodesAreLeftBeforeEnteringWhenOneWasUsed', async () => {
    challengeOnLogin({ enrollmentRequired: false });
    server.use(http.post(`${API}/auth/mfa/verify`, () => HttpResponse.json({ accessToken: 'access-mfa', expiresIn: 900, remainingRecoveryCodes: 9 })));
    const user = userEvent.setup();
    renderLogin();

    await passPassword(user);
    await user.click(await screen.findByRole('button', { name: /usar un código de recuperación/i }));
    await user.type(screen.getByLabelText('Código'), 'AAAAA-BBBBB');
    await user.click(screen.getByRole('button', { name: 'Ingresar' }));

    expect(await screen.findByRole('heading', { name: 'Entraste con un código de recuperación' })).toBeInTheDocument();
    expect(screen.getByText('Te quedan 9 códigos.')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Continuar' }));
    expect(await screen.findByTestId('current-location')).toBeInTheDocument();
  });

  it('enrollsTheSecondFactorAndOnlyContinuesAfterTheRecoveryCodesAreSaved', async () => {
    challengeOnLogin({ enrollmentRequired: true });
    server.use(
      http.post(`${API}/auth/mfa/enrollment/start`, () =>
        HttpResponse.json({ secret: 'JBSWY3DPEHPK3PXP', provisioningUri: 'otpauth://totp/Red%20Escuela:admin%40example.org?secret=JBSWY3DPEHPK3PXP' }),
      ),
      http.post(`${API}/auth/mfa/enrollment/confirm`, () => HttpResponse.json({ accessToken: 'access-enrolled', expiresIn: 900, recoveryCodes: CODES })),
    );
    const user = userEvent.setup();
    renderLogin();

    await passPassword(user);
    expect(await screen.findByRole('heading', { name: 'Activá la verificación en dos pasos' })).toBeInTheDocument();
    expect(await screen.findByTestId('mfa-secret')).toHaveTextContent('JBSW Y3DP EHPK 3PXP');
    await user.type(screen.getByLabelText('Código de 6 dígitos'), '123456');
    await user.click(screen.getByRole('button', { name: 'Activar' }));

    expect(await screen.findByRole('heading', { name: 'Guardá tus códigos de recuperación' })).toBeInTheDocument();
    expect(screen.getByTestId('recovery-codes')).toHaveTextContent('AAAAA-BBBBB');
    const continueButton = screen.getByRole('button', { name: 'Continuar' });
    expect(continueButton).toBeDisabled();
    await user.click(screen.getByLabelText('Guardé mis códigos en un lugar seguro'));
    await user.click(continueButton);

    await waitFor(() => expect(screen.getByTestId('current-location')).toBeInTheDocument());
  });

  it('cancelsBackToThePasswordFormFromTheVerifyStep', async () => {
    challengeOnLogin({ enrollmentRequired: false });
    const user = userEvent.setup();
    renderLogin();

    await passPassword(user);
    await user.click(await screen.findByRole('button', { name: 'Cerrar sesión' }));

    expect(screen.getByRole('heading', { name: 'Ingresá a tu cuenta' })).toBeInTheDocument();
  });
});
