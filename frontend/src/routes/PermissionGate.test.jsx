import { describe, expect, it } from 'vitest';
import { http, HttpResponse } from 'msw';
import { screen } from '@testing-library/react';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PermissionGate } from '@/routes/PermissionGate';

const API = 'http://localhost:8080';

function renderGate(path = 'permisos', role = 'director') {
  return renderWithProviders(
    <PermissionGate role={role} path={path}>
      <p>contenido de la pantalla</p>
    </PermissionGate>,
    { route: `/${role}/${path}` },
  );
}

const grantedCodes = (permissionCodes) => http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes }));

describe('PermissionGate', () => {
  it('renders the screen when the person holds the permission of its main endpoint', async () => {
    server.use(grantedCodes(['identity.read_permission_grid']));
    renderGate();

    expect(await screen.findByText('contenido de la pantalla')).toBeInTheDocument();
  });

  it('shows the no-access state with a way back to home once the permission is gone', async () => {
    server.use(grantedCodes(['audit.read']));
    renderGate();

    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Volver a Inicio' })).toHaveAttribute('href', '/director/inicio');
    expect(screen.queryByText('contenido de la pantalla')).not.toBeInTheDocument();
  });

  it('offers to retry and hides the screen when the permissions cannot be loaded', async () => {
    server.use(http.get(`${API}/me/permissions`, () => new HttpResponse(null, { status: 500 })));
    renderGate();

    expect(await screen.findByRole('button', { name: 'Reintentar' }, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.queryByText('contenido de la pantalla')).not.toBeInTheDocument();
  });

  it('hides the screen while the permissions are loading', () => {
    server.use(http.get(`${API}/me/permissions`, () => new Promise(() => {})));
    renderGate();

    expect(screen.queryByText('contenido de la pantalla')).not.toBeInTheDocument();
    expect(screen.queryByText('No tenés acceso a esta pantalla')).not.toBeInTheDocument();
  });

  it('keeps open a screen that has no mapped permission even with an empty grant list', async () => {
    server.use(grantedCodes([]));
    renderGate('inicio');

    expect(await screen.findByText('contenido de la pantalla')).toBeInTheDocument();
  });

  it('does not ask for the permissions of a student', () => {
    let requested = false;
    server.use(
      http.get(`${API}/me/permissions`, () => {
        requested = true;
        return HttpResponse.json({ permissionCodes: [] });
      }),
    );
    renderGate('pagos', 'alumno');

    expect(screen.getByText('contenido de la pantalla')).toBeInTheDocument();
    expect(requested).toBe(false);
  });
});
