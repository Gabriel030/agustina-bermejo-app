import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes, useLocation } from 'react-router-dom';
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ForcedPasswordChange } from '@/features/identity/pages/ForcedPasswordChange';
import { validateNewPassword } from '@/features/identity/lib/newPasswordValidation';

const API = 'http://localhost:8080';

const logout = vi.fn();
let currentUser;

vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: currentUser, logout }) }));

function LoginProbe() {
  const { state } = useLocation();
  return <p>{state?.passwordChanged ? 'login con aviso de cambio' : 'login'}</p>;
}

function renderPage() {
  return renderWithProviders(
    <Routes>
      <Route path="/cambiar-contrasena" element={<ForcedPasswordChange />} />
      <Route path="/login" element={<LoginProbe />} />
    </Routes>,
    { route: '/cambiar-contrasena' },
  );
}

async function fillForm(user, { current = 'Temporal2026ab', next = 'ClaveNueva2026', repeated = next } = {}) {
  await user.type(screen.getByPlaceholderText('La que te llegó por email'), current);
  await user.type(screen.getByPlaceholderText('Nueva contraseña'), next);
  await user.type(screen.getByPlaceholderText('Repetir contraseña'), repeated);
}

describe('ForcedPasswordChange', () => {
  beforeEach(() => {
    logout.mockReset();
    currentUser = { id: 7, roles: ['DOCENTE'], mustChangePassword: true };
  });

  it('sendsTheTemporaryAndNewPasswordThenSignsOutAndGoesToLoginWithANotice', async () => {
    let sentBody = null;
    server.use(http.put(`${API}/me/password`, async ({ request }) => {
      sentBody = await request.json();
      return new HttpResponse(null, { status: 204 });
    }));
    const user = userEvent.setup();
    renderPage();

    await fillForm(user);
    await user.click(screen.getByRole('button', { name: 'Guardar contraseña' }));

    expect(await screen.findByText('login con aviso de cambio')).toBeInTheDocument();
    expect(sentBody).toEqual({ currentPassword: 'Temporal2026ab', newPassword: 'ClaveNueva2026' });
    expect(logout).toHaveBeenCalledTimes(1);
  });

  it('showsTheBackendMessageAndKeepsTheSessionWhenTheTemporaryPasswordIsWrong', async () => {
    server.use(http.put(`${API}/me/password`, () => HttpResponse.json(errorBody('INVALID_CURRENT_PASSWORD'), { status: 400 })));
    const user = userEvent.setup();
    renderPage();

    await fillForm(user);
    await user.click(screen.getByRole('button', { name: 'Guardar contraseña' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('La contraseña actual no es correcta.');
    expect(logout).not.toHaveBeenCalled();
  });

  it('doesNotCallTheBackendWhenThePasswordsDoNotMatch', async () => {
    let called = false;
    server.use(http.put(`${API}/me/password`, () => {
      called = true;
      return new HttpResponse(null, { status: 204 });
    }));
    const user = userEvent.setup();
    renderPage();

    await fillForm(user, { repeated: 'OtraClave2026' });
    await user.click(screen.getByRole('button', { name: 'Guardar contraseña' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Las contraseñas no coinciden.');
    await waitFor(() => expect(called).toBe(false));
  });

  it('sendsAnAccountWithoutPendingChangeAwayFromTheScreen', () => {
    currentUser = { id: 7, roles: ['DOCENTE'], mustChangePassword: false };
    renderPage();

    expect(screen.queryByRole('button', { name: 'Guardar contraseña' })).not.toBeInTheDocument();
  });

  it('letsThePersonLeaveWithoutChangingThePassword', async () => {
    const user = userEvent.setup();
    renderPage();

    await user.click(screen.getByRole('button', { name: 'Salir' }));

    expect(logout).toHaveBeenCalledTimes(1);
  });
});

describe('validateNewPassword', () => {
  it('rejectsReusingTheTemporaryPassword', () => {
    expect(validateNewPassword({ currentPassword: 'Misma2026pass', newPassword: 'Misma2026pass', repeatedPassword: 'Misma2026pass' }))
      .toBe('La contraseña nueva tiene que ser distinta de la temporal.');
  });

  it('requiresUppercaseAndDigit', () => {
    expect(validateNewPassword({ currentPassword: 'x', newPassword: 'sinnumeroaqui', repeatedPassword: 'sinnumeroaqui' }))
      .toBe('La contraseña debe tener al menos una mayúscula y un número.');
  });

  it('acceptsAValidChange', () => {
    expect(validateNewPassword({ currentPassword: 'Temporal2026ab', newPassword: 'ClaveNueva2026', repeatedPassword: 'ClaveNueva2026' })).toBeNull();
  });
});
