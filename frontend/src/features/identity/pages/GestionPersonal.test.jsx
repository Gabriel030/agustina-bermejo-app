import { beforeEach, describe, expect, it, vi } from 'vitest';
import { errorBody } from '@/test/fixtures/errors';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { GestionPersonal } from './GestionPersonal';
import { staffMember } from '@/test/fixtures/staffRoleChange';

const auth = vi.hoisted(() => ({ roles: ['ADMINISTRATIVO'] }));
vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: auth.roles } }),
}));

const toastMock = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: toastMock }));

const API = 'http://localhost:8080';

vi.setConfig({ testTimeout: 20000 });

function grantRoleChange() {
  server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['identity.change_staff_role'] })));
}

async function openCreateModal(user, label = 'Nuevo personal') {
  await user.click(await screen.findByRole('button', { name: label }));
  return screen.findByRole('dialog');
}

async function fillPersonFields(user) {
  await user.type(screen.getByPlaceholderText('Ej: María'), 'Mara');
  await user.type(screen.getByPlaceholderText('Ej: García'), 'Gil');
  await user.type(screen.getByPlaceholderText('correo@ejemplo.com'), 'mara@demo.test');
  await user.type(screen.getByPlaceholderText('12345678'), '90300011');
}

async function fillRequiredFields(user, role) {
  await fillPersonFields(user);
  await user.click(screen.getByRole('combobox', { name: 'Rol' }));
  await user.click(await screen.findByRole('option', { name: role }));
}

describe('GestionPersonal', () => {
  beforeEach(() => {
    auth.roles = ['ADMINISTRATIVO'];
    toastMock.success.mockClear();
    toastMock.error.mockClear();
    server.use(http.get(`${API}/staff`, () => HttpResponse.json([])));
  });

  it('offers the director every staff role', async () => {
    auth.roles = ['DIRECTOR'];
    grantRoleChange();
    const user = userEvent.setup();
    renderWithProviders(<GestionPersonal />);

    await openCreateModal(user, 'Nuevo integrante');

    expect(await screen.findByRole('switch', { name: 'Administrativo' })).toBeInTheDocument();
    expect(screen.getByRole('switch', { name: 'Docente' })).toBeInTheDocument();
    expect(screen.getByRole('switch', { name: 'Preceptor' })).toBeInTheDocument();
    expect(screen.queryByRole('combobox', { name: 'Rol' })).not.toBeInTheDocument();
  });

  it('creates with the first role and then assigns the whole selection', async () => {
    auth.roles = ['DIRECTOR'];
    grantRoleChange();
    const requests = [];
    server.use(
      http.post(`${API}/staff`, async ({ request }) => {
        requests.push({ method: 'POST', body: await request.json() });
        return HttpResponse.json(staffMember({ id: 88, roles: ['DOCENTE'] }), { status: 201 });
      }),
      http.put(`${API}/staff/:id/roles`, async ({ params, request }) => {
        requests.push({ method: 'PUT', id: params.id, body: await request.json() });
        return HttpResponse.json(staffMember({ id: 88, roles: ['DOCENTE', 'PRECEPTOR'] }));
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<GestionPersonal />);

    await openCreateModal(user, 'Nuevo integrante');
    await fillPersonFields(user);
    await user.click(await screen.findByRole('switch', { name: 'Preceptor' }));
    await user.click(screen.getByRole('switch', { name: 'Docente' }));
    await user.click(screen.getByRole('button', { name: 'Crear personal' }));

    await waitFor(() => expect(toastMock.success).toHaveBeenCalled());
    expect(requests).toHaveLength(2);
    expect(requests[0].body.role).toBe('DOCENTE');
    expect(requests[0].body).not.toHaveProperty('roles');
    expect(requests[1]).toMatchObject({ id: '88', body: { roles: ['DOCENTE', 'PRECEPTOR'] } });
  });

  it('warns which roles are missing when assigning them fails', async () => {
    auth.roles = ['DIRECTOR'];
    grantRoleChange();
    server.use(
      http.post(`${API}/staff`, () => HttpResponse.json(staffMember({ id: 88, apellido: 'Gil', nombre: 'Mara', roles: ['DOCENTE'] }), { status: 201 })),
      http.put(`${API}/staff/:id/roles`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })),
    );
    const user = userEvent.setup();
    renderWithProviders(<GestionPersonal />);

    await openCreateModal(user, 'Nuevo integrante');
    await fillPersonFields(user);
    await user.click(await screen.findByRole('switch', { name: 'Docente' }));
    await user.click(screen.getByRole('switch', { name: 'Preceptor' }));
    await user.click(screen.getByRole('button', { name: 'Crear personal' }));

    await waitFor(() => expect(toastMock.error).toHaveBeenCalledWith(
      'Gil, Mara quedó dado de alta solo como Docente. No pudimos sumarle Preceptor: agregalo desde Roles y permisos.',
    ));
    expect(toastMock.success).not.toHaveBeenCalled();
  });

  it('lists every role of a person and filters by any of them', async () => {
    server.use(http.get(`${API}/staff`, () => HttpResponse.json([
      staffMember({ id: 1, apellido: 'Ríos', roles: ['DOCENTE', 'PRECEPTOR'] }),
      staffMember({ id: 2, apellido: 'Ledesma', roles: ['ADMINISTRATIVO'] }),
    ])));
    const user = userEvent.setup();
    renderWithProviders(<GestionPersonal />);

    expect(await screen.findByText('Docente · Preceptor')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Filtrar (por )?rol/i }));
    expect(await screen.findByRole('checkbox', { name: /Preceptor/ })).toBeInTheDocument();
    await user.click(screen.getByRole('checkbox', { name: /Administrativo/ }));

    await waitFor(() => expect(screen.queryByText('Ledesma, Marcela')).not.toBeInTheDocument());
    expect(screen.getByText('Ríos, Marcela')).toBeInTheDocument();
  });

  it('names the email when another person already uses it', async () => {
    server.use(http.post(`${API}/staff`, () => HttpResponse.json(errorBody('EMAIL_ALREADY_EXISTS'), { status: 400 })));
    const user = userEvent.setup();
    renderWithProviders(<GestionPersonal />);

    await openCreateModal(user);
    await fillRequiredFields(user, 'Docente');
    await user.click(screen.getByRole('button', { name: 'Crear personal' }));

    await waitFor(() => expect(toastMock.error).toHaveBeenCalledWith('Ese correo ya lo usa otra persona. Cargá uno distinto.'));
    expect(screen.getByRole('dialog')).toBeInTheDocument();
  });

  it('tells the user when the DNI or email already exists and keeps the form open', async () => {
    server.use(http.post(`${API}/staff`, () => HttpResponse.json(errorBody('DNI_ALREADY_EXISTS'), { status: 400 })));
    const user = userEvent.setup();
    renderWithProviders(<GestionPersonal />);

    await openCreateModal(user);
    await fillRequiredFields(user, 'Docente');
    await user.click(screen.getByRole('button', { name: 'Crear personal' }));

    await waitFor(() => expect(toastMock.error).toHaveBeenCalledWith('Ya existe una persona con ese DNI o ese email.'));
    expect(screen.getByRole('dialog')).toBeInTheDocument();
  });

  it('confirms the creation and starts the next one with an empty form', async () => {
    server.use(
      http.post(`${API}/staff`, () =>
        HttpResponse.json({
          id: 88,
          nombre: 'Mara',
          apellido: 'Gil',
          dni: '30111222',
          username: '30111222',
          email: 'mara@demo.test',
          telefono: null,
          roles: ['DOCENTE'],
          status: 'ACTIVE',
          createdAt: '2026-12-21T10:00:00',
          lastAccessAt: null,
        }, { status: 201 }),
      ),
    );
    const user = userEvent.setup();
    renderWithProviders(<GestionPersonal />);

    await openCreateModal(user);
    await fillRequiredFields(user, 'Docente');
    await user.click(screen.getByRole('button', { name: 'Crear personal' }));

    await waitFor(() => expect(toastMock.success).toHaveBeenCalled());
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());

    await openCreateModal(user);
    expect(screen.getByPlaceholderText('Ej: María')).toHaveValue('');
  });
});
