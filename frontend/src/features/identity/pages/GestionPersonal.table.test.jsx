import { describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { GestionPersonal } from './GestionPersonal';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: ['ADMINISTRATIVO'] } }),
}));

const API = 'http://localhost:8080';

const ACTIVE_STAFF = [
  { id: 1, nombre: 'Lucía', apellido: 'Gómez', email: 'lucia@demo.test', dni: '30111222', roles: ['DOCENTE'], status: 'ACTIVE', telefono: '1100000000', username: 'u', createdAt: null, lastAccessAt: null },
  { id: 2, nombre: 'Bruno', apellido: 'Aguirre', email: 'bruno@demo.test', dni: '30111333', roles: ['PRECEPTOR'], status: 'ACTIVE', telefono: '1100000000', username: 'u', createdAt: null, lastAccessAt: null },
];
const INACTIVE_STAFF = [
  { id: 3, nombre: 'Carla', apellido: 'Díaz', email: 'carla@demo.test', dni: '30111444', roles: ['DOCENTE'], status: 'INACTIVE', telefono: '1100000000', username: 'u', createdAt: null, lastAccessAt: null },
];

function mockStaff() {
  server.use(
    http.get(`${API}/staff`, ({ request }) => {
      const status = new URL(request.url).searchParams.get('status');
      return HttpResponse.json(status === 'INACTIVE' ? INACTIVE_STAFF : ACTIVE_STAFF);
    }),
  );
}

describe('GestionPersonal table', () => {
  it('shows the page header with its subtitle and a create button with icon', async () => {
    mockStaff();
    renderWithProviders(<GestionPersonal />);

    expect(await screen.findByRole('heading', { level: 1, name: 'Personal' })).toBeInTheDocument();
    expect(screen.getByText('Docentes, preceptores y administrativos del instituto.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Nuevo personal' })).toBeInTheDocument();
  });

  it('shows the counters of both states in the segmented control', async () => {
    mockStaff();
    renderWithProviders(<GestionPersonal />);

    const activos = await screen.findByRole('button', { name: /Activos/ });
    expect(await within(activos).findByText('2')).toBeInTheDocument();
    expect(within(screen.getByRole('button', { name: /Bajas/ })).getByText('1')).toBeInTheDocument();
  });

  it('lists people sorted by name with role pill, DNI and the range footer', async () => {
    mockStaff();
    renderWithProviders(<GestionPersonal />);

    const rows = await screen.findAllByRole('row');
    expect(within(rows[1]).getByText('Aguirre, Bruno')).toBeInTheDocument();
    expect(within(rows[1]).getByText('30111333')).toBeInTheDocument();
    expect(within(rows[1]).getByText('Preceptor')).toBeInTheDocument();
    expect(screen.getByText(/Mostrando 1–2 de 2/)).toBeInTheDocument();
  });

  it('switches to the inactive people', async () => {
    mockStaff();
    const user = userEvent.setup();
    renderWithProviders(<GestionPersonal />);

    await user.click(await screen.findByRole('button', { name: /Bajas/ }));

    expect(await screen.findByText('Díaz, Carla')).toBeInTheDocument();
    expect(screen.queryByText('Aguirre, Bruno')).not.toBeInTheDocument();
  });
});
