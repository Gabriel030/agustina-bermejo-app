import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ThemeProvider } from '@/context/ThemeContext';
import { DirectorLayout } from '@/layouts/DirectorLayout';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: ['DIRECTOR'] }, roles: ['DIRECTOR'], logout: vi.fn() }),
}));

describe('DirectorLayout', () => {
  it('offers the billing screen in the menu', async () => {
    renderWithProviders(<ThemeProvider><DirectorLayout /></ThemeProvider>, { route: '/director/inicio' });

    const user = userEvent.setup();
    await user.click(await screen.findByRole('button', { name: 'Facturación' }));
    await user.click(screen.getByRole('button', { name: /Cobranza/ }));
    expect(screen.getByRole('link', { name: 'Estados de cuenta' })).toHaveAttribute('href', '/director/facturacion');
  });

  it('offers the terms screen in the menu', async () => {
    const user = userEvent.setup();
    renderWithProviders(<ThemeProvider><DirectorLayout /></ThemeProvider>, { route: '/director/inicio' });

    await user.click(screen.getByRole('button', { name: 'Académico' }));
    await user.click(screen.getByRole('button', { name: /Oferta/ }));
    expect(screen.getByRole('link', { name: 'Períodos' })).toHaveAttribute('href', '/director/periodos');
  });
});
