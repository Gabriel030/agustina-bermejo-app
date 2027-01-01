import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { errorBody } from '@/test/fixtures/errors';
import { customRole, permissionGrid, roleCatalog } from '@/test/fixtures/permissions';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PermissionsPage } from './PermissionsPage';

vi.mock('@/hooks/useCan', () => ({ useCan: () => true }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: { success: vi.fn(), error: vi.fn() } }));

const API = 'http://localhost:8080';
const REASON = 'Cambio pedido por dirección';

function serve({ role = {}, entry = {} } = {}) {
  const grid = permissionGrid();
  grid.roles.push({ role: 'TESORERIA', permissionCodes: ['announcement.create'], addedPermissionCodes: [], removedPermissionCodes: [], extendedPersonCount: 0, extensionCounts: [], ...entry });
  server.use(
    http.get(`${API}/roles`, () => HttpResponse.json(roleCatalog([customRole(role)]))),
    http.get(`${API}/permissions/grid`, () => HttpResponse.json(grid)),
  );
}

function record(method, path, response = () => HttpResponse.json(customRole())) {
  const bodies = [];
  server.use(
    http[method](`${API}${path}`, async ({ request }) => {
      bodies.push(await request.json());
      return response();
    }),
  );
  return bodies;
}

async function openRoleAction(user, action) {
  await user.click(await screen.findByRole('button', { name: 'Acciones del rol Tesorería' }));
  await user.click(await screen.findByRole('menuitem', { name: action }));
}

describe('PermissionsPage roles from the backend', () => {
  it('adds a column for a role the code does not know and marks its differences', async () => {
    const user = userEvent.setup();
    serve({ role: { addedCount: 1 }, entry: { addedPermissionCodes: ['announcement.create'] } });
    renderWithProviders(<PermissionsPage />);

    expect(await screen.findByRole('img', { name: /Tesorería: 1 permiso agregado y 0 quitados/ })).toHaveTextContent('+1');
    await user.click(screen.getByRole('button', { name: /^Avisos/ }));
    expect(screen.getByRole('checkbox', { name: 'Crear avisos — Tesorería (agregado sobre la base)' })).toBeChecked();
    expect(screen.getByRole('checkbox', { name: 'Crear avisos — Preceptor' })).not.toBeChecked();
    expect(screen.queryByRole('button', { name: 'Acciones del rol Preceptor' })).not.toBeInTheDocument();
  });

  it('creates a role copying another one without its money permissions', async () => {
    const user = userEvent.setup();
    serve();
    const bodies = record('post', '/roles', () => HttpResponse.json(customRole(), { status: 201 }));
    renderWithProviders(<PermissionsPage />);

    await user.click(await screen.findByRole('button', { name: 'Nuevo rol' }));
    await user.type(screen.getByLabelText('Nombre'), 'Caja');
    await user.selectOptions(screen.getByLabelText('Copiar permisos de'), 'DIRECTOR');
    for (let step = 0; step < 3; step += 1) await user.click(screen.getByRole('button', { name: 'Siguiente' }));
    await user.type(screen.getByLabelText('Motivo'), REASON);
    await user.click(screen.getByRole('button', { name: 'Crear rol' }));

    await waitFor(() => expect(bodies).toHaveLength(1));
    expect(bodies[0]).toMatchObject({ label: 'Caja', copyFromRole: 'DIRECTOR', reason: REASON });
    expect(bodies[0].permissionCodes.sort()).toEqual(['announcement.create', 'announcement.delete']);
  });

  it('edits a role with the same form, locked permissions and today against new', async () => {
    const user = userEvent.setup();
    serve({ role: { version: 3 } });
    const bodies = record('patch', '/roles/TESORERIA');
    renderWithProviders(<PermissionsPage />);

    await openRoleAction(user, 'Editar rol');
    expect(screen.getByLabelText('Copiar permisos de')).toBeDisabled();
    await user.clear(screen.getByLabelText('Nombre'));
    await user.type(screen.getByLabelText('Nombre'), 'Caja');
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));
    expect(screen.getByRole('button', { name: 'Ir a la grilla' })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));
    expect(screen.getByRole('group', { name: 'Nombre' })).toHaveTextContent('Tesorería');
    await user.type(screen.getByLabelText('Motivo'), REASON);
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    await waitFor(() => expect(bodies).toHaveLength(1));
    expect(bodies[0]).toMatchObject({ label: 'Caja', version: 3, reason: REASON });
  });

  it('restores the base of a role only with a reason', async () => {
    const user = userEvent.setup();
    serve({ role: { addedCount: 1 }, entry: { addedPermissionCodes: ['announcement.create'] } });
    const bodies = record('post', '/roles/TESORERIA/restore-base');
    renderWithProviders(<PermissionsPage />);

    await openRoleAction(user, 'Restaurar base');
    expect(screen.getByRole('button', { name: 'Restaurar base' })).toBeDisabled();
    await user.type(screen.getByLabelText('Motivo'), REASON);
    await user.click(screen.getByRole('button', { name: 'Restaurar base' }));

    await waitFor(() => expect(bodies).toEqual([{ reason: REASON, sensitiveConfirmed: false }]));
  });

  it('offers to see the people instead of removing a role that has them', async () => {
    const user = userEvent.setup();
    serve({ role: { personCount: 2 } });
    renderWithProviders(<PermissionsPage />);

    await openRoleAction(user, 'Quitar rol');
    expect(screen.getByRole('dialog')).toHaveTextContent('2 personas asignadas');
    await user.click(screen.getByRole('button', { name: 'Ver personas' }));

    expect(screen.getByRole('tab', { name: 'Por persona' })).toHaveAttribute('aria-selected', 'true');
  });

  it('shows why the server refused to remove a role', async () => {
    const user = userEvent.setup();
    serve();
    const bodies = record('delete', '/roles/TESORERIA', () => HttpResponse.json(errorBody('ROLE_HAS_PEOPLE'), { status: 409 }));
    renderWithProviders(<PermissionsPage />);

    await openRoleAction(user, 'Quitar rol');
    await user.type(screen.getByLabelText('Motivo'), REASON);
    await user.click(screen.getByRole('button', { name: 'Quitar rol' }));

    expect(await screen.findByText(/El rol tiene personas asignadas/)).toBeInTheDocument();
    expect(bodies).toEqual([{ reason: REASON }]);
  });
});
