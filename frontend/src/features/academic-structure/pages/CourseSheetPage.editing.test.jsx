import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { CourseSheetPage } from './CourseSheetPage';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));
vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: { roles: ['PRECEPTOR'] } }) }));

const API = 'http://localhost:8080';
const PERMISSIONS = [
  'academicstructure.manage_offering_cycle',
  'academicstructure.assign_section_instructor',
  'academicstructure.remove_section_instructor',
  'billing.apply_pricing_and_configuration_without_approval',
];

function anEdition(extra = {}) {
  return {
    id: 3,
    status: 'APPROVED',
    termId: 7,
    termName: 'Ciclo lectivo',
    courseId: 10,
    courseName: 'Primeros auxilios',
    programId: null,
    programName: null,
    createdAt: '2099-01-01T00:00:00',
    decidedAt: null,
    decidedByName: null,
    rejectionReason: null,
    submittedAt: null,
    submittedByName: null,
    sectionCount: 1,
    createdByName: 'Preceptor Demo',
    sectionCodes: ['PA-3'],
    preceptorNames: [],
    teachingMode: 'IN_PERSON',
    capacity: 20,
    startDate: '2099-03-01',
    endDate: '2099-07-01',
    registrationStart: null,
    registrationEnd: null,
    ...extra,
  };
}

const SECTION = {
  id: 5,
  name: 'A',
  subjectName: 'Soporte vital',
  capacity: 20,
  status: 'ACTIVE',
  pendingApproval: false,
  instructors: [],
  slots: [{ dayOfWeek: 'MONDAY', startTime: '08:00:00', endTime: '12:00:00', classroomId: 2, classroomName: 'Aula 2' }],
  preceptors: [],
};

const ASSIGNMENT = {
  id: 40,
  instructorId: 1,
  instructorNombre: 'Docente Uno',
  role: 'LEAD',
  startAt: '2099-03-01T00:00:00',
  endAt: '2099-07-01T00:00:00',
  hoursPerWeek: 4,
};

function setup(cycle, { permissions = PERMISSIONS } = {}) {
  const requests = [];
  const record = async ({ request }) => {
    const text = await request.text();
    requests.push({ method: request.method, path: new URL(request.url).pathname, body: text ? JSON.parse(text) : null });
    if (request.method === 'PUT' && request.url.endsWith('/course-settings')) return HttpResponse.json(cycle);
    if (request.method === 'POST') return HttpResponse.json(ASSIGNMENT, { status: 201 });
    return new HttpResponse(null, { status: 204 });
  };
  server.use(
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: permissions })),
    http.get(`${API}/courses/10`, () => HttpResponse.json({ id: 10, name: 'Primeros auxilios', durationMonths: 4 })),
    http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json([cycle])),
    http.get(`${API}/academic-offering-cycles/:id/sections`, () => HttpResponse.json([SECTION])),
    http.get(`${API}/academic-offering-cycles/:id/occupancy`, () =>
      HttpResponse.json({ cycleId: 3, sections: [{ sectionId: 5, kind: 'COURSE', name: 'A', enrolled: 12, waitlisted: 0 }] })),
    http.get(`${API}/course-sections/5/instructors`, () =>
      HttpResponse.json([ASSIGNMENT])),
    http.get(`${API}/instructors`, () => HttpResponse.json([{ id: 1, name: 'Docente Uno' }, { id: 2, name: 'Docente Dos' }])),
    http.get(`${API}/classrooms`, () => HttpResponse.json([{ id: 2, name: 'Aula 2', capacity: 35, status: 'ACTIVE' }])),
    http.get(`${API}/staff`, () => HttpResponse.json([])),
    http.put(`${API}/academic-offering-cycles/3/course-settings`, record),
    http.put(`${API}/course-sections/5/schedule`, record),
    http.post(`${API}/course-sections/5/instructors`, record),
    http.delete(`${API}/course-sections/5/instructors/40`, record),
  );
  return requests;
}

async function openEditor() {
  renderWithProviders(
    <Routes>
      <Route path="/:role/oferta-academica/cursos/:cursoId" element={<CourseSheetPage />} />
    </Routes>,
    { route: '/preceptor/oferta-academica/cursos/10?comision=3' },
  );
  await userEvent.click(await screen.findByRole('button', { name: 'Editar comisión' }));
  await screen.findByRole('group', { name: 'Soporte vital' });
}

describe('CourseSheetPage edition editing', () => {
  it('shows today and new values before saving capacity, instructor and draft schedule', async () => {
    const requests = setup(anEdition({ status: 'DRAFT' }));
    await openEditor();

    const capacity = screen.getByLabelText('Cupo');
    await userEvent.clear(capacity);
    await userEvent.type(capacity, '25');
    await userEvent.selectOptions(screen.getByLabelText('Docente titular'), '2');
    await userEvent.selectOptions(screen.getByLabelText('Día'), 'FRIDAY');
    await userEvent.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    const row = await screen.findByRole('group', { name: 'Cupo' });
    expect(within(row).getByText('20')).toBeInTheDocument();
    expect(within(row).getByText('+ 5')).toBeInTheDocument();
    expect(requests).toEqual([]);

    await userEvent.click(screen.getByRole('button', { name: 'Siguiente' }));
    await userEvent.click(await screen.findByRole('button', { name: 'Aplicar cambios' }));

    await vi.waitFor(() => expect(requests).toHaveLength(4));
    expect(requests[0]).toEqual({ method: 'PUT', path: '/academic-offering-cycles/3/course-settings', body: { capacity: 25 } });
    expect(requests[1]).toEqual({
      method: 'PUT',
      path: '/course-sections/5/schedule',
      body: { slots: [{ classroomId: 2, dayOfWeek: 'FRIDAY', startTime: '08:00:00', endTime: '12:00:00' }] },
    });
    expect(requests[2]).toEqual({ method: 'POST', path: '/course-sections/5/instructors', body: { instructorId: 2, role: 'LEAD' } });
    expect(requests[3]).toEqual({ method: 'DELETE', path: '/course-sections/5/instructors/40', body: null });
  });

  it('does not allow a capacity below the enrolled students', async () => {
    setup(anEdition());
    await openEditor();

    const capacity = screen.getByLabelText('Cupo');
    await userEvent.clear(capacity);
    await userEvent.type(capacity, '11');

    expect(screen.getByText('El cupo no puede ser menor que los 12 inscriptos.', { selector: 'small' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toHaveAttribute('aria-disabled', 'true');
  });

  it('locks the start of a started edition and leaves the approved schedule to the approval circuit', async () => {
    setup(anEdition({ startDate: '2000-03-01' }));
    await openEditor();

    expect(screen.getByText('La comisión ya empezó: el inicio no se puede cambiar.')).toBeInTheDocument();
    expect(screen.getByLabelText('Inicio de cursada')).toBeDisabled();
    expect(screen.getByLabelText('Último día de cursada')).not.toBeDisabled();
    expect(screen.queryByLabelText('Día')).not.toBeInTheDocument();
    expect(screen.getByText('Cambiar el aula o el horario pide autorización.')).toBeInTheDocument();
  });

  it('lets only Dirección change the dates of an approved edition', async () => {
    setup(anEdition(), { permissions: PERMISSIONS.filter((code) => code !== 'billing.apply_pricing_and_configuration_without_approval') });
    await openEditor();

    expect(await screen.findByText('Solo Dirección puede cambiar las fechas de una comisión aprobada.')).toBeInTheDocument();
    expect(screen.getAllByText('Solo Dirección.')).toHaveLength(4);
    expect(screen.getByLabelText('Último día de cursada')).toBeDisabled();
    expect(screen.getByLabelText('Cupo')).not.toBeDisabled();
  });

  it('keeps preceptors read only without the permission to assign them', async () => {
    setup(anEdition());
    await openEditor();

    expect(screen.getByText('Preceptores: Sin preceptor')).toBeInTheDocument();
  });

  it('does not offer to edit a closed edition', async () => {
    setup(anEdition({ status: 'CLOSED' }));
    renderWithProviders(
      <Routes>
        <Route path="/:role/oferta-academica/cursos/:cursoId" element={<CourseSheetPage />} />
      </Routes>,
      { route: '/preceptor/oferta-academica/cursos/10?comision=3' },
    );

    await screen.findByText('Cerrado');
    expect(screen.queryByRole('button', { name: 'Editar comisión' })).not.toBeInTheDocument();
  });
});

async function openMoreActions(cycle, options) {
  const requests = setup(cycle, options);
  server.use(http.post(`${API}/academic-offering-cycles/3/close-registration`, async ({ request }) => {
    requests.push({ body: await request.json() });
    return HttpResponse.json(cycle);
  }));
  renderWithProviders(
    <Routes>
      <Route path="/:role/oferta-academica/cursos/:cursoId" element={<CourseSheetPage />} />
    </Routes>,
    { route: '/director/oferta-academica/cursos/10?comision=3' },
  );
  await userEvent.click(await screen.findByRole('button', { name: 'Más' }));
  return requests;
}

describe('CourseSheetPage edition actions', () => {
  it('closes the registration only after the reason and the confirmation step', async () => {
    const requests = await openMoreActions(anEdition());
    await userEvent.click(screen.getByRole('menuitem', { name: 'Cerrar inscripción' }));

    expect(screen.getByRole('button', { name: 'Revisar' })).toBeDisabled();
    await userEvent.type(screen.getByLabelText('Motivo'), 'Sin docentes');
    await userEvent.click(screen.getByRole('button', { name: 'Revisar' }));
    expect(requests).toEqual([]);

    await userEvent.click(screen.getByRole('button', { name: 'Cerrar inscripción' }));

    await waitFor(() => expect(requests).toEqual([{ body: { reason: 'Sin docentes' } }]));
  });

  it('says who can close the registration when the permission is missing', async () => {
    await openMoreActions(anEdition(), { permissions: ['academicstructure.manage_offering_cycle'] });

    const item = screen.getByRole('menuitem', { name: /Cerrar inscripción/ });

    expect(item).toHaveAttribute('aria-disabled', 'true');
    expect(item).toHaveTextContent('La cierra Dirección o Subdirección.');
  });

  it('suspends the course only after showing the changes for the given reason', async () => {
    const requests = await openMoreActions(anEdition());
    server.use(
      http.get(`${API}/academic-offering-cycles/3/suspension-preview`, () => HttpResponse.json({
        enrolledStudents: 2,
        waitlistedStudents: 1,
        billingEnabled: true,
        installmentsToCancel: 4,
        amountToCancel: { amount: '320000', currency: 'ARS' },
        studentsWithCredit: 1,
        amountToCredit: { amount: '240000', currency: 'ARS' },
        blockedInvoices: 0,
      })),
      http.post(`${API}/academic-offering-cycles/3/suspend`, async ({ request }) => {
        requests.push({ body: await request.json() });
        return HttpResponse.json(anEdition({ status: 'SUSPENDED' }));
      }),
    );
    await userEvent.click(screen.getByRole('menuitem', { name: 'Suspender comisión' }));
    await userEvent.type(screen.getByLabelText('Motivo'), 'Sin docente');
    await userEvent.click(screen.getByRole('button', { name: 'Revisar' }));

    const credit = await screen.findByRole('group', { name: 'Saldo a favor (1 alumno)' });
    expect(credit).toHaveTextContent('240.000');
    expect(requests).toEqual([]);

    await userEvent.click(screen.getByRole('button', { name: 'Suspender comisión' }));

    await waitFor(() => expect(requests).toEqual([{ body: { reason: 'Sin docente' } }]));
  });

  it('keeps the confirmation disabled while an untaught installment needs to be resolved', async () => {
    await openMoreActions(anEdition());
    server.use(http.get(`${API}/academic-offering-cycles/3/suspension-preview`, () => HttpResponse.json({
      enrolledStudents: 1,
      waitlistedStudents: 0,
      billingEnabled: true,
      installmentsToCancel: 0,
      amountToCancel: { amount: '0', currency: 'ARS' },
      studentsWithCredit: 0,
      amountToCredit: { amount: '0', currency: 'ARS' },
      blockedInvoices: 1,
    })));
    await userEvent.click(screen.getByRole('menuitem', { name: 'Suspender comisión' }));
    await userEvent.type(screen.getByLabelText('Motivo'), 'Sin docente');
    await userEvent.click(screen.getByRole('button', { name: 'Revisar' }));

    expect(await screen.findByRole('link', { name: 'Resolvelas en Aprobaciones' })).toHaveAttribute('href', '/aprobaciones/facturacion');
    expect(screen.getByRole('button', { name: 'Suspender comisión' })).toBeDisabled();
  });
});
