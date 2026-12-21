import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PasswordChangeGate } from '@/features/identity/components/PasswordChangeGate';

let currentUser;

vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: currentUser, logout: vi.fn() }) }));

function renderAt(route) {
  return renderWithProviders(
    <PasswordChangeGate>
      <p>Contenido de la app</p>
    </PasswordChangeGate>,
    { route },
  );
}

describe('PasswordChangeGate', () => {
  it('showsTheAppWhenNoPasswordChangeIsPending', () => {
    currentUser = { id: 1, mustChangePassword: false };
    renderAt('/director/inicio');

    expect(screen.getByText('Contenido de la app')).toBeInTheDocument();
  });

  it('showsTheAppToVisitorsWithoutSession', () => {
    currentUser = null;
    renderAt('/login');

    expect(screen.getByText('Contenido de la app')).toBeInTheDocument();
  });

  it('replacesTheAppWithTheChangeScreenWhenAPasswordChangeIsPending', () => {
    currentUser = { id: 1, mustChangePassword: true };
    renderAt('/director/inicio');

    expect(screen.queryByText('Contenido de la app')).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar contraseña' })).toBeInTheDocument();
  });

  it('keepsTheChangeScreenOnItsOwnPath', () => {
    currentUser = { id: 1, mustChangePassword: true };
    renderAt('/cambiar-contrasena');

    expect(screen.getByRole('button', { name: 'Guardar contraseña' })).toBeInTheDocument();
  });
});
