import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { LegajoPersonal } from './LegajoPersonal';

const auth = vi.hoisted(() => ({ roles: ['ADMINISTRATIVO'] }));
vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: auth.roles } }),
}));

const toastMock = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: toastMock }));

const API = 'http://localhost:8080';

function record(role) {
  return {
    id: 89,
    nombre: 'Pedro',
    apellido: 'Paz',
    dni: '90300012',
    username: '90300012',
    email: 'pedro@demo.test',
    telefono: null,
    roles: [role],
    status: 'ACTIVE',
    domicilio: null,
    authProvider: 'LOCAL',
    documentType: 'DNI',
    emailVerified: true,
    failedLoginAttempts: 0,
    lockedUntil: null,
  };
}

function updated(role) {
  const { id, nombre, apellido, dni, username, email, telefono, status } = record(role);
  return { id, nombre, apellido, dni, username, email, telefono, roles: [role], status, createdAt: null, lastAccessAt: null };
}

function mount() {
  return renderWithProviders(
    <Routes>
      <Route path="/:rol/personal/:id" element={<LegajoPersonal />} />
    </Routes>,
    { route: '/director/personal/89' },
  );
}

describe('LegajoPersonal', () => {
  beforeEach(() => {
    toastMock.success.mockClear();
    toastMock.error.mockClear();
  });

  it('lets the director manage teaching staff', async () => {
    auth.roles = ['DIRECTOR'];
    server.use(http.get(`${API}/staff/89`, () => HttpResponse.json(record('DOCENTE'))));
    mount();

    expect(await screen.findByRole('button', { name: 'Editar datos' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Dar de baja' })).toBeInTheDocument();
  });

  it('lets the director manage administrative staff', async () => {
    auth.roles = ['DIRECTOR'];
    server.use(http.get(`${API}/staff/89`, () => HttpResponse.json(record('ADMINISTRATIVO'))));
    mount();

    expect(await screen.findByRole('button', { name: 'Editar datos' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Dar de baja' })).toBeInTheDocument();
  });

it('links the director to the permissions grid filtered by the person', async () => {
  auth.roles = ['DIRECTOR'];
  server.use(http.get(`${API}/staff/89`, () => HttpResponse.json(record('DOCENTE'))));
  mount();

  expect(await screen.findByRole('link', { name: 'Ver permisos' })).toHaveAttribute('href', '/permisos?persona=89');
});

it('does not offer the permissions link to a subdirector', async () => {
  auth.roles = ['SUBDIRECTOR'];
  server.use(http.get(`${API}/staff/89`, () => HttpResponse.json(record('PRECEPTOR'))));
  mount();

  await screen.findByRole('heading', { name: /Paz, Pedro/ });
  expect(screen.queryByRole('link', { name: 'Ver permisos' })).not.toBeInTheDocument();
});

it('does not offer the permissions link to an administrative user', async () => {
  auth.roles = ['ADMINISTRATIVO'];
  server.use(http.get(`${API}/staff/89`, () => HttpResponse.json(record('PRECEPTOR'))));
  mount();

  expect(await screen.findByRole('button', { name: 'Editar datos' })).toBeInTheDocument();
  expect(screen.queryByRole('link', { name: 'Ver permisos' })).not.toBeInTheDocument();
});

  it('explains an invalid email instead of leaving the edit dialog silently open', async () => {
    auth.roles = ['ADMINISTRATIVO'];
    server.use(
      http.get(`${API}/staff/89`, () => HttpResponse.json(record('PRECEPTOR'))),
      http.put(`${API}/staff/89`, () => new HttpResponse(null, { status: 400 })),
    );
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Editar datos' }));
    await user.click(await screen.findByRole('button', { name: /Guardar/ }));

    await waitFor(() => expect(toastMock.error).toHaveBeenCalledWith('Revisá los datos: el email no es válido.'));
  });

  it('warns about current assignments without blocking the withdrawal', async () => {
    auth.roles = ['ADMINISTRATIVO'];
    server.use(
      http.get(`${API}/staff/89`, () => HttpResponse.json(record('PRECEPTOR'))),
      http.get(`${API}/staff/89/withdraw-impact`, () =>
        HttpResponse.json({
          teachingAssignmentCount: 2,
          teachingAssignments: [{ kind: 'COMMISSION', referenceId: 1, label: 'Anatomía A' }],
          preceptorAssignmentCount: 1,
        }),
      ),
    );
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Dar de baja' }));

    expect(await screen.findByText('Tiene 2 asignaciones docentes vigentes.')).toBeInTheDocument();
    expect(screen.getByText('y 1 más')).toBeInTheDocument();
    expect(screen.getByText('Tiene 1 preceptoría asignada.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Confirmar baja' })).toBeEnabled();
  });

  it('lists current and past sections with the role held in each', async () => {
    server.use(
      http.get(`${API}/staff/89`, () => HttpResponse.json(record('DOCENTE'))),
      http.get(`${API}/staff/89/sections`, () =>
        HttpResponse.json({
          current: [{ role: 'TEACHER', kind: 'SUBJECT_SECTION', targetId: 1, name: 'Anatomía A', context: 'Anatomía', code: 'ANA-1' }],
          past: [{ role: 'PRECEPTOR', kind: 'PROGRAM_COHORT', targetId: 2, name: 'Enfermería', context: 'Primer ingreso', code: null }],
        }),
      ),
    );
    const user = userEvent.setup();
    mount();

    const current = await screen.findByRole('table', { name: 'Comisiones en curso' });
    expect(within(current).getByText('Anatomía · Anatomía A')).toBeInTheDocument();
    expect(within(current).getByText('ANA-1 · Docente')).toBeInTheDocument();
    await user.click(screen.getByRole('tab', { name: /Historial/ }));
    const past = await screen.findByRole('table', { name: 'Historial de comisiones' });
    expect(within(past).getByText('Enfermería · Primer ingreso')).toBeInTheDocument();
    expect(within(past).getByText('Preceptor')).toBeInTheDocument();
    expect(within(past).getByText('Cohorte')).toBeInTheDocument();
  });

  it('shows an empty state when the person has no sections', async () => {
    server.use(http.get(`${API}/staff/89`, () => HttpResponse.json(record('ADMINISTRATIVO'))));
    mount();

    expect(await screen.findByText('No tiene comisiones en curso')).toBeInTheDocument();
  });

  it('offers a retry when the sections cannot be loaded', async () => {
    server.use(
      http.get(`${API}/staff/89`, () => HttpResponse.json(record('DOCENTE'))),
      http.get(`${API}/staff/89/sections`, () => new HttpResponse(null, { status: 500 })),
    );
    mount();

    expect(await screen.findByText('No pudimos cargar las comisiones', {}, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('confirms when the contact data was saved', async () => {
    auth.roles = ['ADMINISTRATIVO'];
    server.use(
      http.get(`${API}/staff/89`, () => HttpResponse.json(record('PRECEPTOR'))),
      http.put(`${API}/staff/89`, () => HttpResponse.json(updated('PRECEPTOR'))),
    );
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Editar datos' }));
    await user.click(await screen.findByRole('button', { name: /Guardar/ }));

    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Datos de contacto actualizados'));
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  });

  it('asks for a Hoy/Nuevo confirmation before changing the email and then shows the pending notice', async () => {
    auth.roles = ['ADMINISTRATIVO'];
    let sent = null;
    server.use(
      http.get(`${API}/staff/89`, () => HttpResponse.json(record('PRECEPTOR'))),
      http.put(`${API}/staff/89`, async ({ request }) => {
        sent = await request.json();
        return HttpResponse.json(updated('PRECEPTOR'));
      }),
    );
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Editar datos' }));
    const email = within(await screen.findByRole('dialog')).getByDisplayValue('pedro@demo.test');
    await user.clear(email);
    await user.type(email, 'nuevo@demo.test');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    expect(sent).toBeNull();
    expect(screen.getByRole('group', { name: 'Email' })).toHaveTextContent('Hoypedro@demo.testNuevonuevo@demo.test');
    await user.click(screen.getByRole('button', { name: 'Confirmar y enviar enlace' }));

    expect(await screen.findByText('Cambio de email enviado a confirmar')).toBeInTheDocument();
    expect(sent.email).toBe('nuevo@demo.test');
    expect(screen.getByRole('status')).toHaveTextContent('nuevo@demo.test');
  });

  it('does not add a confirmation step when the email did not change', async () => {
    auth.roles = ['ADMINISTRATIVO'];
    server.use(
      http.get(`${API}/staff/89`, () => HttpResponse.json(record('PRECEPTOR'))),
      http.put(`${API}/staff/89`, () => HttpResponse.json(updated('PRECEPTOR'))),
    );
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Editar datos' }));
    await user.click(await screen.findByRole('button', { name: 'Guardar cambios' }));

    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Datos de contacto actualizados'));
    expect(screen.queryByText('Cambio de email enviado a confirmar')).not.toBeInTheDocument();
  });

  it('shows the 24 h block when the backend refuses the password reset', async () => {
    auth.roles = ['ADMINISTRATIVO'];
    server.use(
      http.get(`${API}/staff/89`, () => HttpResponse.json(record('PRECEPTOR'))),
      http.post(`${API}/staff/89/reset-password`, () =>
        HttpResponse.json(errorBody('STAFF_PASSWORD_RESET_BLOCKED'), { status: 409 }),
      ),
    );
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Resetear contraseña' }));
    await user.click(await screen.findByRole('button', { name: 'Enviar contraseña temporal' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('pasadas 24 horas');
    expect(toastMock.error).not.toHaveBeenCalled();
  });
});

describe('LegajoPersonal — load failure', () => {
  it('shows the error state and loads the record again on retry', async () => {
    let calls = 0;
    server.use(
      http.get(`${API}/staff/89`, () => {
        calls += 1;
        return calls === 1 ? new HttpResponse(null, { status: 500 }) : HttpResponse.json(record('PRECEPTOR'));
      }),
    );
    const user = userEvent.setup();
    mount();

    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos cargar el legajo');
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Paz, Pedro')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('hides the roles and permissions tab without the read permission', async () => {
    auth.roles = ['DIRECTOR'];
    server.use(
      http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['identity.read_staff'] })),
      http.get(`${API}/staff/89`, () => HttpResponse.json(record('DOCENTE'))),
    );
    mount();

    expect(await screen.findByRole('button', { name: 'Editar datos' })).toBeInTheDocument();
    expect(screen.queryByRole('tab', { name: 'Roles y permisos' })).not.toBeInTheDocument();
  });

  it('shows the roles and permissions tab with the read permission', async () => {
    auth.roles = ['DIRECTOR'];
    server.use(
      http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['identity.read_person_permissions'] })),
      http.get(`${API}/staff/89`, () => HttpResponse.json(record('DOCENTE'))),
    );
    mount();

    expect(await screen.findByRole('tab', { name: 'Roles y permisos' })).toBeInTheDocument();
  });
});
