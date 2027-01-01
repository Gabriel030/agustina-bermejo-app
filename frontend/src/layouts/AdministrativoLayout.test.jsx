import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import effective from '../../../backend/src/test/resources/security/role-effective-permissions.json';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ThemeProvider } from '@/context/ThemeContext';
import { StaffLayout } from '@/layouts/StaffLayout';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: ['ADMINISTRATIVO'] }, roles: ['ADMINISTRATIVO'], logout: vi.fn() }),
}));

beforeEach(() => {
  const seeded = effective.roles ?? effective;
  server.use(http.get('http://localhost:8080/me/permissions', () => HttpResponse.json({ permissionCodes: seeded.ADMINISTRATIVO })));
});

describe('AdministrativoLayout', () => {
  it('offers the terms screen in the menu', async () => {
    const user = userEvent.setup();
    renderWithProviders(<ThemeProvider><StaffLayout role="administrativo" /></ThemeProvider>, { route: '/administrativo/inicio' });

    await user.click(screen.getByRole('button', { name: 'Oferta y calendario' }));
    await user.click(await screen.findByRole('button', { name: /^Calendario/ }));
    expect(await screen.findByRole('link', { name: 'Períodos' })).toHaveAttribute('href', '/periodos');
  });

  it('shows the staff groups in order in the top bar with approvals as a shortcut outside them', async () => {
    renderWithProviders(<ThemeProvider><StaffLayout role="administrativo" /></ThemeProvider>, { route: '/administrativo/inicio' });

    await screen.findByRole('button', { name: 'Cobranza' });
    const bar = screen.getByRole('navigation', { name: 'Principal' });
    expect(within(bar).getAllByRole('link').map((link) => link.textContent)).toEqual(['Inicio']);
    expect(within(bar).getAllByRole('button').map((button) => button.textContent)).toEqual(['Personas', 'Ingreso', 'Cursada', 'Cobranza', 'Oferta y calendario', 'Títulos']);
    expect((await screen.findAllByRole('link', { name: 'Aprobaciones' })).every((link) => link.getAttribute('href') === '/aprobaciones')).toBe(true);
  });

  it('shows the home entry of the administrative role', () => {
    renderWithProviders(<ThemeProvider><StaffLayout role="administrativo" /></ThemeProvider>, { route: '/administrativo/inicio' });

    expect(screen.getByRole('link', { name: 'Inicio' })).toHaveAttribute('href', '/inicio');
  });
});
