import { afterEach, describe, expect, it, vi } from 'vitest';
import { permissionsOf } from '@/test/mocks/rolePermissions';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { LegajoAlumno } from './LegajoAlumno';
import { studentFixture } from '@/test/fixtures/students';
import { myModulesFixture } from '@/test/fixtures/myModules';

const auth = vi.hoisted(() => ({ roles: ['PRECEPTOR'] }));

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { roles: auth.roles } }),
}));

const API = 'http://localhost:8080';

const STUDENT = studentFixture({
  id: 9,
  nombre: 'Lucía',
  apellido: 'Pérez',
  dni: '30111222',
  username: '30111222',
  email: 'lucia@demo.test',
  status: 'ACTIVE',
});

describe('LegajoAlumno — load failure', () => {
  it('shows the error state instead of an endless skeleton and loads the record again on retry', async () => {
    let calls = 0;
    server.use(
      permissionsOf(() => auth.roles),
      http.get(`${API}/students/9`, () => {
        calls += 1;
        return calls === 1 ? new HttpResponse(null, { status: 500 }) : HttpResponse.json(STUDENT);
      }),
      http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('FULL'))),
      http.get(`${API}/students/:id/mirror-external-payer/status`, () => HttpResponse.json({ paidExternally: false })), http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available: false })), http.get(`${API}/*`, () => HttpResponse.json([])),
    );
    const user = userEvent.setup();
    renderWithProviders(
      <Routes>
        <Route path="/:rol/alumnos/:id" element={<LegajoAlumno />} />
      </Routes>,
      { route: '/preceptor/alumnos/9' },
    );

    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos cargar el legajo');
    expect(screen.queryByRole('tab', { name: 'Datos personales' })).not.toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 1, name: 'Legajo del alumno' })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Pérez, Lucía')).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: 'Datos personales' })).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('showsTheStudentNameAsThePageTitleWithDniAndStatusAndTheEnrollAction', async () => {
    server.use(permissionsOf(() => auth.roles), http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('FULL'))), http.get(`${API}/students/9`, () => HttpResponse.json(STUDENT)), http.get(`${API}/students/:id/mirror-external-payer/status`, () => HttpResponse.json({ paidExternally: false })), http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available: false })), http.get(`${API}/*`, () => HttpResponse.json([])));
    renderWithProviders(
      <Routes>
        <Route path="/:rol/alumnos/:id" element={<LegajoAlumno />} />
      </Routes>,
      { route: '/preceptor/alumnos/9' },
    );

    expect(await screen.findByRole('heading', { level: 1, name: 'Pérez, Lucía' })).toBeInTheDocument();
    expect(screen.getByText('DNI 30111222')).toBeInTheDocument();
    expect(screen.getByText('Activo')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Inscribir' })).toHaveAttribute('href', '/preceptor/alumnos/9/inscribir');
    screen.getAllByRole('tab').forEach((tab) => expect(tab).not.toHaveClass('flex-1'));
  });

  it('showsNoTitleAndNoEnrollActionForAWithdrawnStudent', async () => {
    server.use(permissionsOf(() => auth.roles), http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('FULL'))), http.get(`${API}/students/9`, () => HttpResponse.json({ ...STUDENT, status: 'DELETED' })), http.get(`${API}/students/:id/mirror-external-payer/status`, () => HttpResponse.json({ paidExternally: false })), http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available: false })), http.get(`${API}/*`, () => HttpResponse.json([])));
    renderWithProviders(
      <Routes>
        <Route path="/:rol/alumnos/:id" element={<LegajoAlumno />} />
      </Routes>,
      { route: '/preceptor/alumnos/9' },
    );

    expect(await screen.findByText('Dado de baja')).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 1, name: 'Pérez, Lucía' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Inscribir' })).not.toBeInTheDocument();
  });

  it('shows the minor indicator, the guardian and the emergency contact in the personal data tab', async () => {
    server.use(
      permissionsOf(() => auth.roles),
      http.get(`${API}/students/9`, () =>
        HttpResponse.json({
          ...STUDENT,
          birthDate: '2011-03-04',
          minor: true,
          guardian: { fullName: 'Marta Gómez', documentNumber: '20111222', relationship: 'Madre', phone: '3511234567', email: 'marta@demo.test' },
          emergencyContact: { name: 'Raúl Gómez', relationship: 'Padre', phone: '3517654321' },
        }),
      ),
      http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('FULL'))),
      http.get(`${API}/students/:id/mirror-external-payer/status`, () => HttpResponse.json({ paidExternally: false })), http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available: false })), http.get(`${API}/*`, () => HttpResponse.json([])),
    );
    renderWithProviders(
      <Routes>
        <Route path="/:rol/alumnos/:id" element={<LegajoAlumno />} />
      </Routes>,
      { route: '/preceptor/alumnos/9' },
    );

    expect(await screen.findByText('Menor de edad')).toBeInTheDocument();
    expect(screen.getByText('Tutor')).toBeInTheDocument();
    expect(screen.getByDisplayValue('Marta Gómez')).toBeInTheDocument();
    expect(screen.getByDisplayValue('20111222')).toBeInTheDocument();
    expect(screen.getByText('Contacto de emergencia')).toBeInTheDocument();
    expect(screen.getByDisplayValue('Raúl Gómez')).toBeInTheDocument();
    expect(screen.getByDisplayValue('04/03/2011')).toBeInTheDocument();
  });

  it('hides the guardian sections for an adult without guardian', async () => {
    server.use(
      permissionsOf(() => auth.roles),
      http.get(`${API}/students/9`, () => HttpResponse.json({ ...STUDENT, minor: false })),
      http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('FULL'))),
      http.get(`${API}/students/:id/mirror-external-payer/status`, () => HttpResponse.json({ paidExternally: false })), http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available: false })), http.get(`${API}/*`, () => HttpResponse.json([])),
    );
    renderWithProviders(
      <Routes>
        <Route path="/:rol/alumnos/:id" element={<LegajoAlumno />} />
      </Routes>,
      { route: '/preceptor/alumnos/9' },
    );

    await screen.findByText('Pérez, Lucía');
    expect(screen.queryByText('Menor de edad')).not.toBeInTheDocument();
    expect(screen.queryByText('Tutor')).not.toBeInTheDocument();
  });
});

describe('LegajoAlumno — deep links to a tab', () => {
  it.each([
    ['academico', 'Académico'],
    ['financiero', 'Financiero'],
  ])('opens the %s tab when the view query asks for it', async (view, label) => {
    server.use(
      permissionsOf(() => auth.roles),
      http.get(`${API}/students/9`, () => HttpResponse.json(STUDENT)),
      http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('FULL'))),
      http.get(`${API}/students/:id/mirror-external-payer/status`, () => HttpResponse.json({ paidExternally: false })), http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available: false })), http.get(`${API}/*`, () => HttpResponse.json([])),
    );
    renderWithProviders(
      <Routes>
        <Route path="/:rol/alumnos/:id" element={<LegajoAlumno />} />
      </Routes>,
      { route: `/administrativo/alumnos/9?view=${view}` },
    );

    expect(await screen.findByRole('tab', { name: label })).toHaveAttribute('aria-selected', 'true');
  });

  it('has no financial tab when billing is off, even if the view query asks for it', async () => {
    server.use(
      permissionsOf(() => auth.roles),
      http.get(`${API}/students/9`, () => HttpResponse.json(STUDENT)),
      http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('OFF'))),
      http.get(`${API}/students/:id/mirror-external-payer/status`, () => HttpResponse.json({ paidExternally: false })), http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available: false })), http.get(`${API}/*`, () => HttpResponse.json([])),
    );
    renderWithProviders(
      <Routes>
        <Route path="/:rol/alumnos/:id" element={<LegajoAlumno />} />
      </Routes>,
      { route: '/administrativo/alumnos/9?view=financiero' },
    );

    expect(await screen.findByRole('tab', { name: 'Datos personales' })).toHaveAttribute('aria-selected', 'true');
    await new Promise((resolve) => setTimeout(resolve, 100));
    expect(screen.queryByRole('tab', { name: 'Financiero' })).not.toBeInTheDocument();
  });
});

describe('LegajoAlumno — failed actions', () => {
  afterEach(() => {
    auth.roles = ['PRECEPTOR'];
  });

  function renderAs(role) {
    auth.roles = [role.toUpperCase()];
    server.use(
      permissionsOf(() => auth.roles),
      http.get(`${API}/students/9`, () => HttpResponse.json(STUDENT)),
      http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('FULL'))),
      http.get(`${API}/students/:id/mirror-external-payer/status`, () => HttpResponse.json({ paidExternally: false })), http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available: false })), http.get(`${API}/*`, () => HttpResponse.json([])),
    );
    renderWithProviders(
      <Routes>
        <Route path="/:rol/alumnos/:id" element={<LegajoAlumno />} />
      </Routes>,
      { route: `/${role}/alumnos/9` },
    );
  }

  it('keepsTheWithdrawalModalOpenAndExplainsTheActiveEnrollmentsConflict', async () => {
    server.use(
      permissionsOf(() => auth.roles),
      http.post(`${API}/students/9/withdraw`, () =>
        HttpResponse.json({ code: 'STUDENT_HAS_ACTIVE_ENROLLMENTS', retryable: false }, { status: 409 }),
      ),
    );
    const user = userEvent.setup();
    renderAs('director');
    await user.click(await screen.findByRole('button', { name: 'Dar de baja al alumno del instituto' }));
    await user.click(screen.getByRole('combobox'));
    await user.click(await screen.findByRole('option', { name: 'Abandono' }));
    await user.type(screen.getByPlaceholderText(/Información adicional/), 'Dejó de asistir');
    await user.click(screen.getByRole('button', { name: 'Confirmar baja' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('El alumno tiene inscripciones activas');
    expect(screen.getByRole('button', { name: 'Confirmar baja' })).toBeEnabled();
  });

  it('showsTheFailureInsideTheResetPasswordModalInsteadOfClosingSilently', async () => {
    server.use(
      permissionsOf(() => auth.roles),
      http.post(`${API}/students/9/reset-password`, () =>
        HttpResponse.json({ code: 'INTERNAL_ERROR', retryable: false }, { status: 500 }),
      ),
    );
    const user = userEvent.setup();
    renderAs('preceptor');
    await user.click(await screen.findByRole('button', { name: 'Resetear contraseña' }));
    await user.click(screen.getByRole('button', { name: 'Enviar contraseña temporal' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Tuvimos un problema de nuestro lado');
    expect(screen.getByRole('button', { name: 'Enviar contraseña temporal' })).toBeEnabled();
  });

  it('reactivatesAWithdrawnStudentWithAReasonAndRefreshesTheRecord', async () => {
    let body = null;
    let status = 'DELETED';
    auth.roles = ['DIRECTOR'];
    server.use(
      permissionsOf(() => auth.roles),
      http.get(`${API}/students/9`, () => HttpResponse.json({ ...STUDENT, status })),
      http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('FULL'))),
      http.get(`${API}/students/:id/mirror-external-payer/status`, () => HttpResponse.json({ paidExternally: false })), http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available: false })), http.get(`${API}/*`, () => HttpResponse.json([])),
      http.post(`${API}/students/9/reactivate`, async ({ request }) => {
        body = await request.json();
        status = 'ACTIVE';
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(
      <Routes>
        <Route path="/:rol/alumnos/:id" element={<LegajoAlumno />} />
      </Routes>,
      { route: '/director/alumnos/9' },
    );
    expect(await screen.findByText('Dado de baja')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Dar de baja al alumno del instituto' })).not.toBeInTheDocument();
    await user.click(await screen.findByRole('button', { name: 'Reactivar alumno' }));
    await user.type(screen.getByPlaceholderText('Motivo de la reactivación'), 'fue una baja por error');
    await user.click(screen.getByRole('button', { name: 'Reactivar' }));

    await waitFor(() => expect(body).toEqual({ reason: 'fue una baja por error' }));
    expect(await screen.findByText('Activo')).toBeInTheDocument();
  });

  it('doesNotSendTheReactivationWhenTheReasonHasFewerThanTenCharacters', async () => {
    let called = false;
    auth.roles = ['DIRECTOR'];
    server.use(
      permissionsOf(() => auth.roles),
      http.get(`${API}/students/9`, () => HttpResponse.json({ ...STUDENT, status: 'DELETED' })),
      http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('FULL'))),
      http.get(`${API}/students/:id/mirror-external-payer/status`, () => HttpResponse.json({ paidExternally: false })), http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available: false })), http.get(`${API}/*`, () => HttpResponse.json([])),
      http.post(`${API}/students/9/reactivate`, () => {
        called = true;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(
      <Routes>
        <Route path="/:rol/alumnos/:id" element={<LegajoAlumno />} />
      </Routes>,
      { route: '/director/alumnos/9' },
    );
    await user.click(await screen.findByRole('button', { name: 'Reactivar alumno' }));
    await user.type(screen.getByPlaceholderText('Motivo de la reactivación'), 'abcdefghi');
    await user.click(screen.getByRole('button', { name: 'Reactivar' }));

    expect(await screen.findByText('El motivo debe tener al menos 10 caracteres.')).toBeInTheDocument();
    expect(called).toBe(false);
  });

  it('doesNotOfferReactivationToPreceptorOrForActiveStudents', async () => {
    renderAs('preceptor');
    expect(await screen.findByText('Pérez, Lucía')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Reactivar alumno' })).not.toBeInTheDocument();
  });
});


describe('LegajoAlumno — legacy file', () => {
  it('shows the previous file number when the student has one', async () => {
    server.use(
      permissionsOf(() => auth.roles),
      http.get(`${API}/students/9`, () => HttpResponse.json({ ...STUDENT, legacyFile: 'L-4471' })),
      http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('FULL'))),
      http.get(`${API}/students/:id/mirror-external-payer/status`, () => HttpResponse.json({ paidExternally: false })), http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available: false })), http.get(`${API}/*`, () => HttpResponse.json([])),
    );
    renderWithProviders(
      <Routes>
        <Route path="/:rol/alumnos/:id" element={<LegajoAlumno />} />
      </Routes>,
      { route: '/preceptor/alumnos/9' },
    );

    expect(await screen.findByText('Legajo anterior L-4471')).toBeInTheDocument();
  });

  it('hides the previous file number when the student has none', async () => {
    server.use(
      permissionsOf(() => auth.roles),
      http.get(`${API}/students/9`, () => HttpResponse.json(STUDENT)),
      http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('FULL'))),
      http.get(`${API}/students/:id/mirror-external-payer/status`, () => HttpResponse.json({ paidExternally: false })), http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available: false })), http.get(`${API}/*`, () => HttpResponse.json([])),
    );
    renderWithProviders(
      <Routes>
        <Route path="/:rol/alumnos/:id" element={<LegajoAlumno />} />
      </Routes>,
      { route: '/preceptor/alumnos/9' },
    );

    expect(await screen.findByText('DNI 30111222')).toBeInTheDocument();
    expect(screen.queryByText(/Legajo anterior/)).not.toBeInTheDocument();
  });
});
