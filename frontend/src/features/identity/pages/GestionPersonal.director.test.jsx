import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { formatearFecha } from '@/lib/comisiones';
import { GestionPersonal } from './GestionPersonal';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Dora', apellido: 'Rey', roles: ['DIRECTOR'] } }),
}));

const API = 'http://localhost:8080';

const STAFF = [
  { id: 1, nombre: 'Lucía', apellido: 'Gómez', email: 'lucia@demo.test', dni: '30111222', roles: ['ADMINISTRATIVO'], status: 'ACTIVE', telefono: '1100000000', username: 'u', createdAt: '2026-03-05T10:00:00', lastAccessAt: '2026-12-01T09:30:00' },
  { id: 2, nombre: 'Bruno', apellido: 'Aguirre', email: 'bruno@ejemplo.test', dni: '30111333', roles: ['SUBDIRECTOR'], status: 'ACTIVE', telefono: '1100000000', username: 'u', createdAt: null, lastAccessAt: null },
];

function mockStaff(requests = []) {
  server.use(
    http.get(`${API}/staff`, ({ request }) => {
      requests.push(new URL(request.url).search);
      return HttpResponse.json(STAFF);
    }),
  );
}

describe('GestionPersonal as director', () => {
  it('offersNewMemberButtonAndNameOrEmailSearch', async () => {
    mockStaff();
    renderWithProviders(<GestionPersonal />);

    expect(await screen.findByRole('button', { name: 'Nuevo integrante' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Nuevo personal' })).not.toBeInTheDocument();
    expect(screen.getByPlaceholderText('Buscar por nombre o correo')).toBeInTheDocument();
  });

  it('listsPersonAndRoleWithoutDniColumn', async () => {
    mockStaff();
    renderWithProviders(<GestionPersonal />);

    const rows = await screen.findAllByRole('row');
    expect(within(rows[1]).getByText('Aguirre, Bruno')).toBeInTheDocument();
    expect(within(rows[1]).getByText('Subdirector')).toBeInTheDocument();
    expect(screen.queryByText('30111333')).not.toBeInTheDocument();
    expect(screen.queryByRole('columnheader', { name: /DNI/ })).not.toBeInTheDocument();
  });

  it('showsCreatedAtAndLastAccessColumnsWithDashWhenThereIsNoData', async () => {
    mockStaff();
    renderWithProviders(<GestionPersonal />);

    const rows = await screen.findAllByRole('row');
    expect(screen.getByRole('columnheader', { name: /Alta/ })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: /Último acceso/ })).toBeInTheDocument();
    expect(within(rows[1]).getAllByText('—')).toHaveLength(2);
    expect(within(rows[2]).getByText(formatearFecha('2026-03-05T10:00:00'))).toBeInTheDocument();
    expect(within(rows[2]).getByText(formatearFecha('2026-12-01T09:30:00'))).toBeInTheDocument();
  });

  it('searchesByEmailInTheBrowserWithoutAskingTheServer', async () => {
    const requests = [];
    mockStaff(requests);
    const user = userEvent.setup();
    renderWithProviders(<GestionPersonal />);

    await screen.findByText('Aguirre, Bruno');
    await user.type(screen.getByPlaceholderText('Buscar por nombre o correo'), 'ejemplo.test');

    await waitFor(() => expect(screen.queryByText('Gómez, Lucía')).not.toBeInTheDocument());
    expect(screen.getByText('Aguirre, Bruno')).toBeInTheDocument();
    expect(requests.every((search) => !search.includes('search='))).toBe(true);
  });
});
