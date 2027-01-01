import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { typeDate } from '@/test/typeDate';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PersonPermissionsTab } from './PersonPermissionsTab';

vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: { id: 1, roles: ['DIRECTOR'] } }) }));

const API = 'http://localhost:8080';

function useScenario(myCodes) {
  const calls = [];
  server.use(
    http.get(`${API}/staff/1`, () => HttpResponse.json({ id: 1, nombre: 'Marta', apellido: 'Ruiz', roles: ['DIRECTOR'], status: 'ACTIVE' })),
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: myCodes })),
    http.get(`${API}/staff/:id/permissions`, () =>
      HttpResponse.json({
        role: 'PRECEPTOR',
        permissions: [
          {
            code: 'announcement.delete',
            module: 'announcement',
            description: 'Eliminar avisos',
            sensitive: false,
            source: 'ADDED',
            extension: {
              id: 7,
              role: 'PRECEPTOR',
              permission: 'announcement.delete',
              effect: 'ADDED',
              reason: 'Reemplaza a la secretaria',
              grantedBy: 1,
              grantedAt: '2027-01-01T10:00:00',
              expiresAt: '2027-12-31T23:59:59',
            },
          },
        ],
      }),
    ),
    http.post(`${API}/staff/:id/permissions`, async ({ request }) => {
      calls.push({ method: 'POST', body: await request.json() });
      return HttpResponse.json(
        { id: 8, role: 'PRECEPTOR', permission: 'billing.payment.revoke', effect: 'ADDED', reason: 'x', grantedBy: 1, grantedAt: '2027-01-01T10:00:00', expiresAt: '2030-01-31T23:59:59' },
        { status: 201 },
      );
    }),
    http.delete(`${API}/staff/:id/permissions/:extensionId`, async ({ params }) => {
      calls.push({ method: 'DELETE', extensionId: params.extensionId });
      return new HttpResponse(null, { status: 204 });
    }),
    http.post(`${API}/staff/:id/permissions/restore`, async ({ request }) => {
      calls.push({ method: 'RESTORE', body: await request.json() });
      return HttpResponse.json({ restoredCount: 1 });
    }),
  );
  return calls;
}

const MANAGER = ['identity.manage_person_permissions', 'announcement.create', 'announcement.delete', 'billing.payment.revoke'];

function mount() {
  return renderWithProviders(<PersonPermissionsTab person={{ id: 89, nombre: 'Ana', apellido: 'Pérez', roles: ['PRECEPTOR'], status: 'ACTIVE' }} />);
}

async function openAnnouncements(user) {
  await user.click(await screen.findByRole('button', { name: /Avisos/ }));
}

async function confirm(user) {
  await user.type(screen.getByLabelText('Motivo (obligatorio)'), 'Cubre una licencia');
  await user.click(screen.getByRole('button', { name: 'Confirmar' }));
}

describe('PersonPermissionsTab', () => {
  it('showsEffectivePermissionsWithTheirOrigin', async () => {
    useScenario(MANAGER);
    const user = userEvent.setup();
    mount();
    await openAnnouncements(user);

    expect(screen.getByRole('switch', { name: 'Eliminar avisos' })).toBeChecked();
    expect(screen.getByRole('switch', { name: 'Crear avisos' })).not.toBeChecked();
    expect(screen.getByText('Agregado')).toBeInTheDocument();
    expect(screen.getByText('1 ampliados · 0 reducidos')).toBeInTheDocument();
  });

  it('grantsAndRevokesOnlyAfterConfirmation', async () => {
    const calls = useScenario(MANAGER);
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: /Facturación/ }));
    await user.click(screen.getByRole('switch', { name: 'Revocar la aprobación de un pago' }));
    await openAnnouncements(user);
    await user.click(screen.getByRole('switch', { name: 'Eliminar avisos' }));
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await user.type(screen.getByLabelText('Motivo (obligatorio)'), 'Cubre una licencia');

    await user.click(screen.getByRole('checkbox'));
    expect(screen.getByRole('button', { name: 'Confirmar' })).toBeDisabled();
    expect(calls).toHaveLength(0);

    await typeDate(user, screen.getByLabelText('Vence el (obligatorio)'), '2030-01-31');
    await user.click(screen.getByRole('button', { name: 'Confirmar' }));

    await waitFor(() => expect(calls).toHaveLength(2));
    expect(calls).toContainEqual({
      method: 'POST',
      body: {
        role: 'PRECEPTOR',
        permission: 'billing.payment.revoke',
        effect: 'ADDED',
        reason: 'Cubre una licencia',
        expiresAt: '2030-01-31T23:59:59',
        sensitiveConfirmed: true,
      },
    });
    expect(calls).toContainEqual({ method: 'DELETE', extensionId: '7' });
  });

  it('grantsAndRemovesTheMenuPermissionTogetherWithItsScreen', async () => {
    const screenCode = 'document.debt-exception.issue';
    const menuCode = 'menu.show_debt_exception_certificates';
    const calls = useScenario([...MANAGER, screenCode, menuCode]);
    server.use(
      http.get(`${API}/permissions/catalog`, () =>
        HttpResponse.json({
          modules: [
            { module: 'certificate', permissions: [{ code: screenCode, description: 'Emitir constancias por excepción', fixedToDirector: false, directorIrrevocable: false, sensitive: false, kind: 'CHANGE' }] },
            { module: 'menu', permissions: [{ code: menuCode, description: 'Ver constancias por excepción en el menú', fixedToDirector: false, directorIrrevocable: false, sensitive: false, kind: 'VIEW' }] },
          ],
        }),
      ),
    );
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: /Menú/ }));
    await user.click(screen.getByRole('button', { name: /Certificados de egreso/ }));
    await user.click(screen.getByRole('switch', { name: 'Emitir constancias por excepción' }));
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await confirm(user);

    await waitFor(() => expect(calls.map((call) => call.body.permission)).toEqual([screenCode, menuCode]));
  });

  it('restoresTheRolePermissions', async () => {
    const calls = useScenario(MANAGER);
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Volver a lo del rol' }));
    await confirm(user);

    await waitFor(() => expect(calls).toEqual([{ method: 'RESTORE', body: { role: 'PRECEPTOR', reason: 'Cubre una licencia', sensitiveConfirmed: false } }]));
  });

  it('isReadOnlyWithoutTheManagePermission', async () => {
    useScenario(['announcement.create']);
    const user = userEvent.setup();
    mount();
    await openAnnouncements(user);

    expect(screen.getByRole('switch', { name: 'Crear avisos' })).toBeDisabled();
    expect(screen.getAllByText('Solo el ADMIN puede cambiar los permisos de una persona.').length).toBeGreaterThan(0);
  });

  it('saysWhoGrantedAnExtension', async () => {
    useScenario(MANAGER);
    server.use(http.get(`${API}/staff/1`, () => HttpResponse.json({ id: 1, nombre: 'Carla', apellido: 'Gómez', roles: ['DIRECTOR'], status: 'ACTIVE' })));
    const user = userEvent.setup();
    mount();
    await openAnnouncements(user);

    expect(await screen.findByText('Otorgado por Carla Gómez')).toBeInTheDocument();
  });

  it('opensTheRoleEditorFromTheTab', async () => {
    useScenario([...MANAGER, 'identity.change_staff_role']);
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Editar roles' }));

    expect(await screen.findByRole('dialog', { name: 'Roles de Pérez, Ana' })).toBeInTheDocument();
  });

  it('explainsWhoCanChangeTheRolesWhenTheActorCannot', async () => {
    useScenario(['announcement.create']);
    mount();

    expect(await screen.findByRole('button', { name: 'Editar roles' })).toBeDisabled();
    expect(screen.getByText('No podés cambiar estos roles. Pedíselo al ADMIN.')).toBeInTheDocument();
  });

  it('offersToReactivateAnInactivePerson', async () => {
    useScenario([...MANAGER, 'identity.reactivate_staff']);
    const onShowData = vi.fn();
    const user = userEvent.setup();
    renderWithProviders(<PersonPermissionsTab person={{ id: 89, nombre: 'Ana', apellido: 'Pérez', roles: ['PRECEPTOR'], status: 'INACTIVE' }} onShowData={onShowData} />);

    await user.click(await screen.findByRole('button', { name: 'Ir a reactivar' }));

    expect(onShowData).toHaveBeenCalled();
  });

  it('letsChooseWhichRoleToReviewWhenThereAreSeveral', async () => {
    useScenario(MANAGER);
    renderWithProviders(<PersonPermissionsTab person={{ id: 89, nombre: 'Ana', apellido: 'Pérez', roles: ['PRECEPTOR', 'DOCENTE'], status: 'ACTIVE' }} />);

    expect(await screen.findByRole('radio', { name: 'Docente' })).toBeInTheDocument();
  });
});
