import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom';
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { AuthProvider } from '@/context/AuthContext';
import { Login } from '@/features/identity/pages/Login';

vi.mock('@react-oauth/google', () => ({
  GoogleLogin: ({ onSuccess }) => (
    <button type="button" onClick={() => onSuccess({ credential: 'google-id-token' })}>Google</button>
  ),
}));

const API = 'http://localhost:8080';

function RegistrationProbe() {
  return <div data-testid="token">{useLocation().state?.googleIdToken}</div>;
}

describe('Login with an unknown Google account', () => {
  it('takesTheTokenToTheRegistrationFormWithoutCreatingTheAccount', async () => {
    const user = userEvent.setup();
    server.use(http.post(`${API}/auth/google`, () => HttpResponse.json(errorBody('GOOGLE_ACCOUNT_NOT_REGISTERED'), { status: 404 })));
    render(
      <MemoryRouter initialEntries={['/login']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<Login />} />
            <Route path="/registrarse" element={<RegistrationProbe />} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>,
    );

    await user.click(screen.getByRole('button', { name: 'Google' }));
    await user.click(await screen.findByRole('button', { name: 'Continuar' }));

    expect(screen.getByTestId('token')).toHaveTextContent('google-id-token');
  });
});
