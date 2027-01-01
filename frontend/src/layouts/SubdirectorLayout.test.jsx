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
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: ['SUBDIRECTOR'] }, roles: ['SUBDIRECTOR'], logout: vi.fn() }),
}));

function renderLayout() {
  return renderWithProviders(<ThemeProvider><StaffLayout role="subdirector" /></ThemeProvider>, { route: '/subdirector/inicio' });
}

beforeEach(() => {
  const seeded = effective.roles ?? effective;
  server.use(http.get('http://localhost:8080/me/permissions', () => HttpResponse.json({ permissionCodes: seeded.SUBDIRECTOR })));
});

describe('SubdirectorLayout', () => {
  it('shows the staff entries with the permissions link at the end', async () => {
    renderLayout();

    expect((await screen.findAllByRole('link', { name: 'Aprobaciones' })).every((link) => link.getAttribute('href') === '/aprobaciones')).toBe(true);
    const bar = screen.getByRole('navigation', { name: 'Principal' });
    expect(within(bar).getAllByRole('link').map((link) => link.textContent)).toEqual(['Inicio', 'Roles y permisos']);
    expect(within(bar).getAllByRole('button').map((button) => button.textContent)).toEqual(['Personas', 'Ingreso', 'Cursada', 'Cobranza', 'Oferta y calendario', 'Títulos']);
  });

  it('shows the same home entry as the administrative role', () => {
    renderLayout();

    expect(screen.getByRole('link', { name: 'Inicio' })).toHaveAttribute('href', '/inicio');
  });

  it('lists the titles screens without the exception certificates', async () => {
    const user = userEvent.setup();
    renderLayout();

    await user.click(screen.getByRole('button', { name: 'Títulos' }));
    const rows = screen.getAllByRole('button', { name: /\(\d+\)$/ });
    expect(rows.map((row) => row.textContent)).toEqual(['Constancias(1)', 'Egresos(4)']);
    await user.click(rows[0]);
    expect(screen.queryByRole('link', { name: 'Constancia por excepción de deuda' })).not.toBeInTheDocument();
  });
});
