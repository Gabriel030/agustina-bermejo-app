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

    const links = await screen.findAllByRole('link', { name: 'Facturación', hidden: true });
    expect(links[0]).toHaveAttribute('href', '/director/facturacion');
  });

  it('offers the terms screen in the menu', async () => {
    const user = userEvent.setup();
    renderWithProviders(<ThemeProvider><DirectorLayout /></ThemeProvider>, { route: '/director/inicio' });

    await user.click(screen.getByRole('button', { name: 'Académico' }));
    await user.click(screen.getByRole('button', { name: /Oferta y períodos/ }));
    expect(screen.getByRole('link', { name: 'Períodos' })).toHaveAttribute('href', '/director/periodos');
  });

  it('shows the closure sheet title in the mobile header on the closure sheet route', async () => {
    renderWithProviders(<ThemeProvider><DirectorLayout /></ThemeProvider>, { route: '/director/cierre-de-comision/abc' });

    const title = await screen.findAllByText('Cierre de comisión');
    expect(title.some((node) => node.className.includes('min-[1220px]:hidden'))).toBe(true);
  });
});
