import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { errorBody } from '@/test/fixtures/errors';
import { permissionCatalog, permissionGrid } from '@/test/fixtures/permissions';
import { staffMember, staffRoleChangeImpact } from '@/test/fixtures/staffRoleChange';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { restoreViewport, useCompactViewport } from '@/test/compactViewport';
import { PermissionsPage } from './PermissionsPage';

const toastMock = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: toastMock }));

const auth = vi.hoisted(() => ({ roles: ['DIRECTOR'] }));
vi.mock('@/context/AuthContext', async (importOriginal) => ({
  ...(await importOriginal()),
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Directora', roles: auth.roles } }),
}));

const API = 'http://localhost:8080';
const VALID_REASON = 'Pasa a trabajar en administración';

const staffList = [
  staffMember(),
  staffMember({ id: 32, nombre: 'Julián', apellido: 'Ferreyra', dni: '20111223', roles: ['PRECEPTOR'] }),
  staffMember({ id: 10, nombre: 'Ana', apellido: 'Directora', dni: '20111000', roles: ['DIRECTOR'] }),
];

function serveStaff(list = staffList) {
  server.use(http.get(`${API}/staff`, () => HttpResponse.json(list)));
}

async function openPersonTab(user) {
  await user.click(await screen.findByRole('tab', { name: 'Por persona' }));
}

async function openRoleChange(user, name = 'Cambiar rol de Quiroga, Marcela') {
  await openPersonTab(user);
  await user.click(await screen.findByRole('button', { name }));
  return screen.findByRole('dialog');
}

async function goToConfirmStep(user, dialog, roleName = 'Administrativo', currentRole = 'Preceptor') {
  await user.click(within(dialog).getByRole('switch', { name: currentRole }));
  await user.click(within(dialog).getByRole('switch', { name: roleName }));
  await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));
}

describe('PermissionsPage by person tab', () => {
  beforeEach(() => {
    toastMock.success.mockClear();
    restoreViewport();
    serveStaff();
  });

  it('lists the staff with their role and locks the ADMIN with a tooltip', async () => {
    const user = userEvent.setup();
    renderWithProviders(<PermissionsPage />);
    await openPersonTab(user);

    expect(await screen.findByText('Quiroga, Marcela')).toBeInTheDocument();
    const lockedRole = screen.getByLabelText(/El rol del ADMIN no se puede cambiar\. Rol bloqueado/);
    expect(lockedRole).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Cambiar rol de Directora, Ana' })).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Ver permisos de Directora, Ana' })).toBeInTheDocument();
  });

  it('searches the staff on the server with the typed term', async () => {
    const user = userEvent.setup();
    const searches = [];
    server.use(
      http.get(`${API}/staff`, ({ request }) => {
        searches.push(new URL(request.url).searchParams.get('search'));
        return HttpResponse.json(staffList);
      }),
    );
    renderWithProviders(<PermissionsPage />);
    await openPersonTab(user);
    await user.type(await screen.findByRole('searchbox', { name: 'Buscar personas' }), 'Quir');

    await vi.waitFor(() => expect(searches).toContain('Quir'));
  });

  it('shows an empty state when the search finds nobody', async () => {
    const user = userEvent.setup();
    serveStaff([]);
    renderWithProviders(<PermissionsPage />);
    await openPersonTab(user);

    expect(await screen.findByText('Todavía no hay personal cargado')).toBeInTheDocument();
  });

  it('shows an error state with retry when the staff cannot be loaded', async () => {
    const user = userEvent.setup();
    server.use(http.get(`${API}/staff`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderWithProviders(<PermissionsPage />);
    await openPersonTab(user);

    expect(await screen.findByRole('button', { name: /Reintentar/ })).toBeInTheDocument();
  });

  it('changes the role in two steps and sends the reason', async () => {
    const user = userEvent.setup();
    const bodies = [];
    server.use(
      http.put(`${API}/staff/:id/roles`, async ({ request }) => {
        bodies.push(await request.json());
        return HttpResponse.json(staffMember({ roles: ['ADMINISTRATIVO'] }));
      }),
    );
    renderWithProviders(<PermissionsPage />);
    const dialog = await openRoleChange(user);

    expect(within(dialog).getByText('Paso 1 de 2')).toBeInTheDocument();
    expect(within(dialog).getByRole('button', { name: 'Continuar' })).toBeDisabled();
    await goToConfirmStep(user, dialog);

    expect(await within(dialog).findByText('Paso 2 de 2')).toBeInTheDocument();
    expect(await within(dialog).findByText('Gana 1 permiso')).toBeInTheDocument();
    expect(within(dialog).getByText('Pierde 1 permiso')).toBeInTheDocument();
    expect(within(dialog).getByText(/pierde la sesión abierta/)).toBeInTheDocument();

    await user.click(within(dialog).getByRole('button', { name: 'Confirmar cambio' }));
    expect(bodies).toHaveLength(0);
    const reasonField = within(dialog).getByLabelText('Motivo del cambio (obligatorio)');
    expect(reasonField).toHaveAccessibleDescription(/Escribí un motivo de al menos 10 caracteres\./);

    await user.type(reasonField, VALID_REASON);
    await user.click(within(dialog).getByRole('button', { name: 'Confirmar cambio' }));

    await vi.waitFor(() => expect(bodies).toEqual([{ roles: ['ADMINISTRATIVO'], reason: VALID_REASON }]));
    await vi.waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Quiroga, Marcela ahora es Administrativo.'));
  });

  it('adds a second role and sends both', async () => {
    const user = userEvent.setup();
    const bodies = [];
    const impactQueries = [];
    server.use(
      http.get(`${API}/staff/role-change-impact`, ({ request }) => {
        impactQueries.push(new URL(request.url).searchParams.get('toRoles'));
        return HttpResponse.json(staffRoleChangeImpact({ toRoles: ['ADMINISTRATIVO', 'PRECEPTOR'], lostPermissions: [] }));
      }),
      http.put(`${API}/staff/:id/roles`, async ({ request }) => {
        bodies.push(await request.json());
        return HttpResponse.json(staffMember({ roles: ['ADMINISTRATIVO', 'PRECEPTOR'] }));
      }),
    );
    renderWithProviders(<PermissionsPage />);
    const dialog = await openRoleChange(user);
    await user.click(within(dialog).getByRole('switch', { name: 'Administrativo' }));
    expect(within(dialog).getByText(/Los permisos de cada uno no se suman/)).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));

    expect(await within(dialog).findByRole('group', { name: 'Roles' })).toBeInTheDocument();
    expect(within(dialog).getByRole('group', { name: 'Rol al ingresar' })).toBeInTheDocument();
    expect(within(dialog).getByText(/elegir con qué rol entrar/)).toBeInTheDocument();
    await user.type(within(dialog).getByLabelText('Motivo del cambio (obligatorio)'), VALID_REASON);
    await user.click(within(dialog).getByRole('button', { name: 'Confirmar cambio' }));

    const [first, second] = [bodies, impactQueries];
    await vi.waitFor(() => expect(first).toHaveLength(1));
    expect([...first[0].roles].sort()).toEqual(['ADMINISTRATIVO', 'PRECEPTOR']);
    expect(second[0].split(',').sort()).toEqual(['ADMINISTRATIVO', 'PRECEPTOR']);
  });

  function serveImpactByRoles() {
    const comparisons = [];
    server.use(
      http.get(`${API}/staff/role-change-impact`, ({ request }) => {
        const params = new URL(request.url).searchParams;
        const fromRoles = params.get('fromRoles').split(',');
        const toRoles = params.get('toRoles').split(',');
        comparisons.push(`${fromRoles.join()}>${toRoles.join()}`);
        const unchanged = fromRoles.join() === toRoles.join();
        return HttpResponse.json(staffRoleChangeImpact({ fromRoles, toRoles, ...(unchanged && { gainedPermissions: [], lostPermissions: [] }) }));
      }),
    );
    return comparisons;
  }

  it('comparesTheEntryRoleBeforeAndAfterWhenAHigherRoleIsAdded', async () => {
    const user = userEvent.setup();
    const comparisons = serveImpactByRoles();
    renderWithProviders(<PermissionsPage />);
    const dialog = await openRoleChange(user);
    await user.click(within(dialog).getByRole('switch', { name: 'Administrativo' }));
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));

    const entry = await within(dialog).findByRole('group', { name: 'Rol al ingresar' });
    expect(entry).toHaveTextContent(/Preceptor.*Administrativo.*Cambia/);
    expect(within(dialog).getByRole('group', { name: 'Permisos' })).toHaveTextContent('+1 / −1');
    expect(within(dialog).getByText('Gana 1 permiso')).toBeInTheDocument();
    expect(comparisons).toContain('PRECEPTOR>ADMINISTRATIVO');
  });

  it('reportsNoPermissionDifferenceWhenTheEntryRoleStaysTheSame', async () => {
    const user = userEvent.setup();
    serveStaff([staffMember({ roles: ['ADMINISTRATIVO'] })]);
    serveImpactByRoles();
    renderWithProviders(<PermissionsPage />);
    const dialog = await openRoleChange(user);
    await user.click(within(dialog).getByRole('switch', { name: 'Preceptor' }));
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));

    const permissions = await within(dialog).findByRole('group', { name: 'Permisos' });
    expect(permissions).toHaveTextContent('Sin diferencia');
    expect(within(dialog).queryByText(/Gana \d/)).not.toBeInTheDocument();
  });

  it('locks the roles the actor cannot assign and keeps them selected', async () => {
    const user = userEvent.setup();
    auth.roles = ['SUBDIRECTOR'];
    serveStaff([staffMember({ roles: ['ADMINISTRATIVO'] })]);
    renderWithProviders(<PermissionsPage />);
    const dialog = await openRoleChange(user);

    const locked = within(dialog).getByRole('switch', { name: 'Administrativo' });
    expect(locked).toBeDisabled();
    expect(locked).toBeChecked();
    expect(within(dialog).getByRole('switch', { name: 'Subdirector' })).toBeDisabled();
    expect(within(dialog).getByRole('switch', { name: 'Docente' })).toBeEnabled();
    expect(within(dialog).getAllByText('Solo Dirección asigna o quita este rol.').length).toBeGreaterThan(0);
    auth.roles = ['DIRECTOR'];
  });

  it('does not allow leaving a person without roles', async () => {
    const user = userEvent.setup();
    renderWithProviders(<PermissionsPage />);
    const dialog = await openRoleChange(user);
    await user.click(within(dialog).getByRole('switch', { name: 'Preceptor' }));

    expect(within(dialog).getByRole('button', { name: 'Continuar' })).toBeDisabled();
  });

  it('blocks the confirmation when the teacher has active teaching assignments', async () => {
    const user = userEvent.setup();
    serveStaff([staffMember({ roles: ['DOCENTE'] })]);
    server.use(
      http.get(`${API}/staff/role-change-impact`, () =>
        HttpResponse.json(
          staffRoleChangeImpact({
            fromRoles: ['DOCENTE'],
            teachingAssignmentCount: 2,
            teachingAssignments: [
              { kind: 'COMMISSION', label: 'Matemática I - Comisión A', referenceId: 5 },
              { kind: 'EXAM_BOARD', label: 'Mesa de diciembre', referenceId: 9 },
            ],
          }),
        ),
      ),
    );
    renderWithProviders(<PermissionsPage />);
    const dialog = await openRoleChange(user);
    await goToConfirmStep(user, dialog, 'Preceptor', 'Docente');

    expect(await within(dialog).findByText(/No se puede cambiar el rol: tiene 2 asignaciones docentes\./)).toBeInTheDocument();
    expect(within(dialog).getByText(/Comisión: Matemática I - Comisión A/)).toBeInTheDocument();
    expect(within(dialog).getByText(/Mesa de examen: Mesa de diciembre/)).toBeInTheDocument();
    expect(within(dialog).getByRole('button', { name: 'Confirmar cambio' })).toBeDisabled();
  });

  it('shows the translated message when the backend rejects the change with a conflict', async () => {
    const user = userEvent.setup();
    server.use(http.put(`${API}/staff/:id/roles`, () => HttpResponse.json(errorBody('STAFF_HAS_ACTIVE_TEACHING_ASSIGNMENTS'), { status: 409 })));
    renderWithProviders(<PermissionsPage />);
    const dialog = await openRoleChange(user);
    await goToConfirmStep(user, dialog);
    await within(dialog).findByText('Gana 1 permiso');
    await user.type(within(dialog).getByLabelText('Motivo del cambio (obligatorio)'), VALID_REASON);
    await user.click(within(dialog).getByRole('button', { name: 'Confirmar cambio' }));

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('La persona tiene clases, actas o mesas asignadas');
    expect(toastMock.success).not.toHaveBeenCalled();
  });

  it('shows a retry state when the impact cannot be calculated', async () => {
    const user = userEvent.setup();
    server.use(http.get(`${API}/staff/role-change-impact`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderWithProviders(<PermissionsPage />);
    const dialog = await openRoleChange(user);
    await goToConfirmStep(user, dialog);

    expect(await within(dialog).findByText('No pudimos calcular el impacto')).toBeInTheDocument();
    expect(within(dialog).getByRole('button', { name: 'Confirmar cambio' })).toBeDisabled();
  });

  it('opens the role change in a bottom sheet on a compact viewport', async () => {
    const user = userEvent.setup();
    useCompactViewport();
    renderWithProviders(<PermissionsPage />);
    const sheet = await openRoleChange(user);

    expect(sheet).toHaveAttribute('data-slot', 'sheet-content');
    expect(within(sheet).getByText('Paso 1 de 2')).toBeInTheDocument();
    restoreViewport();
  });
});

describe('PermissionsPage filtered by person', () => {
  beforeEach(() => {
    restoreViewport();
    serveStaff();
    server.use(http.get(`${API}/staff/31`, () => HttpResponse.json(staffMember())));
  });

  it('shows the banner and marks the role column of the person', async () => {
    renderWithProviders(<PermissionsPage />, { route: '/director/permisos?persona=31' });

    const banner = await screen.findByRole('region', { name: 'Filtro por persona' });
    expect(within(banner).getByText('Quiroga, Marcela')).toBeInTheDocument();
    expect(within(banner).getByRole('button', { name: 'Cambiar rol' })).toBeInTheDocument();
    expect(await screen.findByText('Su rol')).toBeInTheDocument();
  });

  it('marks every role column of a person with several roles', async () => {
    server.use(http.get(`${API}/staff/31`, () => HttpResponse.json(staffMember({ roles: ['DOCENTE', 'PRECEPTOR'] }))));
    renderWithProviders(<PermissionsPage />, { route: '/director/permisos?persona=31' });

    const banner = await screen.findByRole('region', { name: 'Filtro por persona' });
    expect(within(banner).getByText(/que tiene/)).toHaveTextContent('los roles Docente, Preceptor');
    await vi.waitFor(() => expect(screen.getAllByText('Su rol')).toHaveLength(2));
  });

  it('removes the banner when the filter is cleared', async () => {
    const user = userEvent.setup();
    renderWithProviders(<PermissionsPage />, { route: '/director/permisos?persona=31' });

    await user.click(await screen.findByRole('button', { name: 'Quitar filtro' }));

    expect(screen.queryByRole('region', { name: 'Filtro por persona' })).not.toBeInTheDocument();
    expect(screen.queryByText('Su rol')).not.toBeInTheDocument();
  });

  it('warns that editing a permission changes the role for everyone who has it', async () => {
    const user = userEvent.setup();
    renderWithProviders(<PermissionsPage />, { route: '/director/permisos?persona=31' });
    await user.click(await screen.findByRole('button', { name: /^Avisos/ }));
    await user.click(await screen.findByRole('checkbox', { name: 'Crear avisos — Preceptor' }));

    const notice = await screen.findByRole('region', { name: 'Personas afectadas: Preceptor' });
    expect(notice).toHaveTextContent('Este cambio afecta a las 2 personas con rol Preceptor');
  });

  it('always lists the affected people in the review, even when there are none', async () => {
    const user = userEvent.setup();
    server.use(
      http.get(`${API}/permissions/catalog`, () => HttpResponse.json(permissionCatalog())),
      http.get(`${API}/permissions/grid`, () => HttpResponse.json(permissionGrid())),
    );
    renderWithProviders(<PermissionsPage />);
    await user.click(await screen.findByRole('button', { name: /^Avisos/ }));
    await user.click(await screen.findByRole('checkbox', { name: 'Crear avisos — Administrativo' }));
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    const dialog = await screen.findByRole('dialog');
    const notice = await within(dialog).findByRole('region', { name: 'Personas afectadas: Administrativo' });
    expect(notice).toHaveTextContent('Este cambio afecta a las 0 personas con rol Administrativo');
  });
});

describe('PermissionsByPersonTab customized permissions', () => {
  it('countsTheExtensionsOfEachPersonAndLinksToTheirRecord', async () => {
    auth.roles = ['DIRECTOR'];
    serveStaff();
    server.use(
      http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['identity.read_person_permissions'] })),
      http.get(`${API}/staff/:id/permissions`, ({ params }) =>
        HttpResponse.json({
          role: 'PRECEPTOR',
          permissions: params.id === '32'
            ? [{
                code: 'announcement.delete',
                module: 'announcement',
                description: 'Eliminar avisos',
                sensitive: false,
                source: 'ADDED',
                extension: { id: 7, role: 'PRECEPTOR', permission: 'announcement.delete', effect: 'ADDED', reason: 'x', grantedBy: 10, grantedAt: '2027-01-01T10:00:00', expiresAt: '2027-12-31T23:59:59' },
              }]
            : [],
        }),
      ),
    );
    const user = userEvent.setup();
    renderWithProviders(<PermissionsPage />);
    await openPersonTab(user);

    expect(await screen.findByRole('link', { name: '1 personalizado: ver en la ficha de Ferreyra, Julián' })).toHaveAttribute('href', '/personal/32?tab=permisos');
    expect(screen.getAllByRole('link', { name: /personalizado/ })).toHaveLength(1);
  });
});
