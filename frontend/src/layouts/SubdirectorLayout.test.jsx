import { describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ThemeProvider } from '@/context/ThemeContext';
import { SubdirectorLayout } from '@/layouts/SubdirectorLayout';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: ['SUBDIRECTOR'] }, roles: ['SUBDIRECTOR'], logout: vi.fn() }),
}));

function renderLayout() {
  return renderWithProviders(<ThemeProvider><SubdirectorLayout /></ThemeProvider>, { route: '/subdirector/inicio' });
}

describe('SubdirectorLayout', () => {
  it('shows the staff entries with the permissions link at the end', async () => {
    renderLayout();

    expect((await screen.findAllByRole('link', { name: 'Aprobaciones' })).every((link) => link.getAttribute('href') === '/subdirector/aprobaciones')).toBe(true);
    const bar = screen.getByRole('navigation', { name: 'Principal' });
    expect(within(bar).getAllByRole('link').map((link) => link.textContent)).toEqual(['Inicio', 'Roles y permisos']);
    expect(within(bar).getAllByRole('button').map((button) => button.textContent)).toEqual(['Personas', 'Ingreso', 'Cursada', 'Cobranza', 'Oferta y calendario', 'Títulos']);
  });

  it('shows the same home entry as the administrative role', () => {
    renderLayout();

    expect(screen.getByRole('link', { name: 'Inicio' })).toHaveAttribute('href', '/subdirector/inicio');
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
