import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ThemeProvider } from '@/context/ThemeContext';
import { StaffLayout } from '@/layouts/StaffLayout';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: ['DIRECTOR'] }, roles: ['DIRECTOR'], logout: vi.fn() }),
}));

describe('DirectorLayout', () => {
  it('offers the billing screen in the menu', async () => {
    renderWithProviders(<ThemeProvider><StaffLayout role="director" /></ThemeProvider>, { route: '/director/inicio' });

    const user = userEvent.setup();
    await user.click(await screen.findByRole('button', { name: 'Cobranza' }));
    await user.click(screen.getByRole('button', { name: /^Cobrar/ }));
    expect(screen.getByRole('link', { name: 'Estados de cuenta' })).toHaveAttribute('href', '/facturacion');
  });

  it('offers the terms screen in the menu', async () => {
    const user = userEvent.setup();
    renderWithProviders(<ThemeProvider><StaffLayout role="director" /></ThemeProvider>, { route: '/director/inicio' });

    await user.click(screen.getByRole('button', { name: 'Oferta y calendario' }));
    await user.click(screen.getByRole('button', { name: /^Calendario/ }));
    expect(screen.getByRole('link', { name: 'Períodos' })).toHaveAttribute('href', '/periodos');
  });
});
