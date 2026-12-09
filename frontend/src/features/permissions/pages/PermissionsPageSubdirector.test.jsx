import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { permissionCatalog, permissionGridReadOnly } from '@/test/fixtures/permissions';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PermissionsPage } from './PermissionsPage';

const API = 'http://localhost:8080';

function serveReadOnlyGrid() {
  server.use(
    http.get(`${API}/permissions/catalog`, () => HttpResponse.json(permissionCatalog())),
    http.get(`${API}/permissions/grid`, () => HttpResponse.json(permissionGridReadOnly())),
  );
}

describe('PermissionsPage for a subdirector (read-only grid)', () => {
  it('shows the notice that only the Director can change permissions', async () => {
    serveReadOnlyGrid();
    renderWithProviders(<PermissionsPage />);

    expect(await screen.findByText('Estás viendo la grilla en modo lectura.')).toBeInTheDocument();
    expect(screen.getByText(/Solo el Director puede modificar los permisos\./)).toBeInTheDocument();
  });

  it('describes the screen as read-only instead of the editing description', async () => {
    serveReadOnlyGrid();
    renderWithProviders(<PermissionsPage />);

    expect(await screen.findByText('Mirá qué puede hacer cada rol en cada módulo.')).toBeInTheDocument();
    expect(screen.queryByText(/Cada cambio pide un motivo/)).not.toBeInTheDocument();
  });

  it('offers no edit controls', async () => {
    serveReadOnlyGrid();
    renderWithProviders(<PermissionsPage />);

    await screen.findByText('Estás viendo la grilla en modo lectura.');
    expect(screen.queryByRole('checkbox')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Revisar y guardar' })).not.toBeInTheDocument();
  });

  it('hides the tab list when the only view is by role', async () => {
    serveReadOnlyGrid();
    renderWithProviders(<PermissionsPage />);

    expect(await screen.findByText('Estás viendo la grilla en modo lectura.')).toBeInTheDocument();
    expect(screen.queryByRole('tablist')).not.toBeInTheDocument();
    expect(screen.queryByRole('tabpanel', { hidden: true })).not.toBeInTheDocument();
    expect(screen.getByRole('region', { name: 'Permisos por módulo y rol' })).toBeInTheDocument();
  });

  it('hides the by person tab and never requests staff data', async () => {
    serveReadOnlyGrid();
    const staffRequests = [];
    server.events.on('request:start', ({ request }) => {
      if (new URL(request.url).pathname.startsWith('/staff')) staffRequests.push(request.url);
    });
    renderWithProviders(<PermissionsPage />);

    await screen.findByText('Estás viendo la grilla en modo lectura.');
    expect(screen.queryByRole('tab', { name: 'Por persona' })).not.toBeInTheDocument();
    expect(staffRequests).toEqual([]);
    server.events.removeAllListeners();
  });

  it('falls back to the by role tab without staff requests when a person is in the url', async () => {
    serveReadOnlyGrid();
    const staffRequests = [];
    server.events.on('request:start', ({ request }) => {
      if (new URL(request.url).pathname.startsWith('/staff')) staffRequests.push(request.url);
    });
    renderWithProviders(<PermissionsPage />, { route: '/subdirector/permisos?persona=31' });

    await screen.findByText('Estás viendo la grilla en modo lectura.');
    expect(screen.queryByRole('tablist')).not.toBeInTheDocument();
    expect(screen.queryByText('Su rol')).not.toBeInTheDocument();
    expect(staffRequests).toEqual([]);
    server.events.removeAllListeners();
  });
});
