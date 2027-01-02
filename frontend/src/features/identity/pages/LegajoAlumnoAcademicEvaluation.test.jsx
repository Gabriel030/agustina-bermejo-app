import { describe, expect, it, vi } from 'vitest';
import { permissionsOf } from '@/test/mocks/rolePermissions';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { LegajoAlumno } from './LegajoAlumno';
import { studentFixture } from '@/test/fixtures/students';

const auth = vi.hoisted(() => ({ roles: ['PRECEPTOR'] }));

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { roles: auth.roles } }),
}));

const API = 'http://localhost:8080';

const PROGRAM_ENROLLMENT = { id: 4, programId: 2, programName: 'Tecnicatura en Gestión Cultural', status: 'ENROLLED', studentId: 9 };
const COURSE_ENROLLMENT = { id: 7, courseId: 3, courseName: 'Fotografía digital', status: 'ENROLLED', studentId: 9, enrollmentDate: '2026-03-01T00:00:00' };

function section(overrides) {
  return {
    id: 11,
    programEnrollmentId: 4,
    sectionId: 1,
    sectionName: 'A',
    subjectId: 1,
    subjectCode: 'HA1',
    subjectName: 'Historia del Arte I',
    curricularYear: 1,
    curricularTerm: 'FIRST',
    attemptNumber: 1,
    status: 'APPROVED',
    finalScore: 8.5,
    schedule: 'Lun 18:30-21:30',
    slots: [],
    instructorTitular: 'Marcos Peña',
    instructorAdjunto: 'Sin adjunto',
    finalGradeType: 'FINAL_EXAM',
    droppedAt: '2026-12-01T10:00:00',
    enrolledAt: '2026-03-01T10:00:00',
    ...overrides,
  };
}

const SECTIONS = [
  section({}),
  section({ id: 12, sectionId: 2, sectionName: 'B', subjectId: 2, subjectName: 'Gestión de Proyectos', curricularYear: 2, curricularTerm: 'SECOND', status: 'FAILED', finalScore: 3, instructorTitular: 'Julia Ferrero', instructorAdjunto: 'Raúl Díaz' }),
];

function mockStudent({ programs = [PROGRAM_ENROLLMENT], courses = [] } = {}) {
  const gradeRequests = [];
  server.use(
    permissionsOf(() => auth.roles),
    http.get(`${API}/students/9`, () => HttpResponse.json(studentFixture({ id: 9, nombre: 'Valentina', apellido: 'Suárez', status: 'ACTIVE' }))),
    http.get(`${API}/students/9/program-enrollments`, () => HttpResponse.json(programs)),
    http.get(`${API}/students/9/course-enrollments`, () => HttpResponse.json(courses)),
    http.get(`${API}/program-enrollments/4/progress`, () =>
      HttpResponse.json({
        programEnrollmentId: 4,
        creditosAcumulados: 62,
        usesCredits: true,
        creditosRequeridos: 120,
        promedioGeneral: 7.84,
        hasActiveCoursework: true,
        elegibleParaCompletar: false,
        obligatoriasPendientes: ['Antropología Cultural', 'Legislación Cultural'],
        gruposElectivos: [{ electiveGroupId: 1, electiveGroupName: 'Electivas de gestión', minRequired: 2, maxAllowed: 3, cantidadAprobada: 2, cumplido: true }],
      })),
    http.get(`${API}/program-enrollments/4/section-enrollments`, () => HttpResponse.json(SECTIONS)),
    http.get(`${API}/program-enrollments/4/attendance-summary`, () =>
      HttpResponse.json([])),
    http.get(`${API}/section-enrollments/:id/attendance`, () => HttpResponse.json([])),
    http.get(`${API}/section-enrollments/:id/grade-items`, ({ params }) => {
      gradeRequests.push(params.id);
      return HttpResponse.json(
        params.id === '12'
          ? [{ id: 1, enrollmentId: 12, examBoardId: 1, type: 'EXAM', sequenceNumber: 1, score: 3, date: '2026-04-15T10:00:00' }]
          : [],
      );
    }),
    http.get(`${API}/course-enrollments/7/progress`, () =>
      HttpResponse.json({ courseEnrollmentId: 7, elegibleParaCompletar: false, modulosPendientes: ['Edición y revelado'],
        moduleEnrollments: [{ sectionEnrollmentId: 31, moduleId: 5, moduleName: 'Edición y revelado', sectionName: 'Comisión A', status: 'ENROLLED' }] })),
  );
  return gradeRequests;
}

function renderLegajo() {
  return renderWithProviders(
    <Routes>
      <Route path="/alumnos/:id" element={<LegajoAlumno />} />
    </Routes>,
    { route: '/alumnos/9' },
  );
}

function mockRegularity(overrides) {
  const requests = [];
  server.use(
    permissionsOf(() => auth.roles),
    http.get(`${API}/regular-certificates/eligibility`, ({ request }) => {
      requests.push(new URL(request.url).search);
      return HttpResponse.json({
        enrollmentId: 4,
        kind: 'PROGRAM',
        billingMode: 'OFF',
        attendanceControlled: true,
        institutionallyRegular: true,
        paymentStanding: 'VERIFIED',
        reasons: [],
        ...overrides,
      });
    }),
  );
  return requests;
}

describe('LegajoAlumno academic and evaluation tabs', () => {
  it('shows the cohort code of the selected program in the academic tab', async () => {
    auth.roles = ['ADMINISTRATIVO'];
    mockStudent({ programs: [{ ...PROGRAM_ENROLLMENT, cohortCode: '2020-1C' }] });
    mockRegularity();
    const user = userEvent.setup();
    renderLegajo();
    await user.click(await screen.findByRole('tab', { name: 'Académico' }));

    expect(await screen.findByText('2020-1C')).toBeInTheDocument();
  });

  it('shows Sin cohorte when the selected program has no cohort', async () => {
    auth.roles = ['ADMINISTRATIVO'];
    mockStudent();
    mockRegularity();
    const user = userEvent.setup();
    renderLegajo();
    await user.click(await screen.findByRole('tab', { name: 'Académico' }));

    expect(await screen.findByText('Sin cohorte')).toBeInTheDocument();
  });

  it('offers Completar to Administrativo and only explains who completes it to a preceptor', async () => {
    mockStudent();
    mockRegularity();
    const user = userEvent.setup();

    auth.roles = ['PRECEPTOR'];
    const preceptor = renderLegajo();
    await user.click(await screen.findByRole('tab', { name: 'Académico' }));
    expect(await screen.findByText('Lo completa Administrativo')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Completar' })).not.toBeInTheDocument();
    preceptor.unmount();

    auth.roles = ['ADMINISTRATIVO'];
    renderLegajo();
    await user.click(await screen.findByRole('tab', { name: 'Académico' }));
    expect(await screen.findByRole('button', { name: 'Completar' })).toBeInTheDocument();
  });

  it('completes the missing cohort with the suggestion after confirming', async () => {
    auth.roles = ['ADMINISTRATIVO'];
    let completed = false;
    mockStudent();
    mockRegularity();
    server.use(
      permissionsOf(() => auth.roles),
      http.get(`${API}/students/9/program-enrollments`, () =>
        HttpResponse.json([completed ? { ...PROGRAM_ENROLLMENT, enrollmentDate: '2023-03-14T10:00:00', cohortCode: '2023-1C' } : PROGRAM_ENROLLMENT]),
      ),
      http.get(`${API}/program-enrollments/4/cohort-suggestion`, () => HttpResponse.json({ cohortCode: '2023-1C', enrollmentDate: '2023-03-14' })),
      http.post(`${API}/program-enrollments/4/cohort`, () => {
        completed = true;
        return HttpResponse.json({ ...PROGRAM_ENROLLMENT, enrollmentDate: '2023-03-14T10:00:00', cohortCode: '2023-1C' });
      }),
    );
    const user = userEvent.setup();
    renderLegajo();
    await user.click(await screen.findByRole('tab', { name: 'Académico' }));
    await user.click(await screen.findByRole('button', { name: 'Completar' }));

    const dialog = await screen.findByRole('alertdialog');
    expect(await within(dialog).findByText(/Cohorte 2023-1C, según su inscripción del 14\/03\/2023/)).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Confirmar 2023-1C' }));

    await waitFor(() => expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument());
    expect(await screen.findByText('2023-1C')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Completar' })).not.toBeInTheDocument();
  });

  it('disables the confirmation when there is no cohort to suggest', async () => {
    auth.roles = ['ADMINISTRATIVO'];
    mockStudent();
    mockRegularity();
    const user = userEvent.setup();
    renderLegajo();
    await user.click(await screen.findByRole('tab', { name: 'Académico' }));
    await user.click(await screen.findByRole('button', { name: 'Completar' }));

    const dialog = await screen.findByRole('alertdialog');
    expect(await within(dialog).findByText(/No hay una cohorte de la carrera para sugerir/)).toBeInTheDocument();
    expect(within(dialog).getByRole('button', { name: 'Confirmar' })).toBeDisabled();
  });

  it('shows the server message and keeps the dialog open when saving the cohort fails', async () => {
    auth.roles = ['ADMINISTRATIVO'];
    mockStudent();
    mockRegularity();
    server.use(
      permissionsOf(() => auth.roles),
      http.get(`${API}/program-enrollments/4/cohort-suggestion`, () => HttpResponse.json({ cohortCode: '2023-1C', enrollmentDate: '2023-03-14' })),
      http.post(`${API}/program-enrollments/4/cohort`, () => HttpResponse.json({ code: 'INTERNAL_ERROR', retryable: false }, { status: 500 })),
    );
    const user = userEvent.setup();
    renderLegajo();
    await user.click(await screen.findByRole('tab', { name: 'Académico' }));
    await user.click(await screen.findByRole('button', { name: 'Completar' }));
    const dialog = await screen.findByRole('alertdialog');
    await user.click(await within(dialog).findByRole('button', { name: 'Confirmar 2023-1C' }));

    expect(await within(dialog).findByRole('alert')).toHaveTextContent(/problema de nuestro lado/);
    expect(screen.getByRole('alertdialog')).toBeInTheDocument();
  });

  it('shows Alumno regular once, apart from the career state, with a confirmar when payments cannot be verified', async () => {
    auth.roles = ['ADMINISTRATIVO'];
    mockStudent();
    const requests = mockRegularity({ paymentStanding: 'TO_CONFIRM' });
    const user = userEvent.setup();
    renderLegajo();

    await user.click(await screen.findByRole('tab', { name: 'Académico' }));

    expect(await screen.findByText('Alumno regular · a confirmar')).toBeInTheDocument();
    expect(screen.getByText('Pagos a confirmar')).toBeInTheDocument();
    expect(screen.getByText('Con cursada activa')).toBeInTheDocument();
    expect(screen.getAllByText(/Alumno regular/)).toHaveLength(1);
    expect(requests).toEqual(['?kind=PROGRAM&enrollmentId=4']);
    auth.roles = ['PRECEPTOR'];
  });

  it('explains why a student is not regular', async () => {
    auth.roles = ['DIRECTOR'];
    mockStudent();
    mockRegularity({ institutionallyRegular: false, reasons: ['FREE_IN_ACTIVE_SECTION'] });
    const user = userEvent.setup();
    renderLegajo();

    await user.click(await screen.findByRole('tab', { name: 'Académico' }));

    expect(await screen.findByText('No es alumno regular')).toBeInTheDocument();
    expect(screen.getByText('Libre por inasistencias en una cursada activa')).toBeInTheDocument();
    auth.roles = ['PRECEPTOR'];
  });

  it('does not ask for regularity when the role cannot see it', async () => {
    mockStudent();
    const requests = mockRegularity();
    const user = userEvent.setup();
    renderLegajo();

    await user.click(await screen.findByRole('tab', { name: 'Académico' }));

    expect(await screen.findByText('Con cursada activa')).toBeInTheDocument();
    expect(requests).toEqual([]);
    expect(screen.queryByText(/Alumno regular/)).not.toBeInTheDocument();
  });

  it('shows progress numbers and the enrolled subjects with their attendance', async () => {
    mockStudent();
    const user = userEvent.setup();
    renderLegajo();

    await user.click(await screen.findByRole('tab', { name: 'Académico' }));

    expect(await screen.findByText('62')).toBeInTheDocument();
    expect(screen.getByText('7,84')).toBeInTheDocument();
    expect(screen.getByText('Con cursada activa')).toBeInTheDocument();
    expect(screen.getByText('Todavía no')).toBeInTheDocument();
    const subjectRow = (await screen.findByText('Historia del Arte I')).closest('tr');
    expect(within(subjectRow).getByText('Aprobada')).toBeInTheDocument();
    expect(within(subjectRow).getByText('—')).toBeInTheDocument();
    expect(within(subjectRow).getByText('8,5')).toBeInTheDocument();
    expect(screen.queryByText('Disponible próximamente')).not.toBeInTheDocument();
  });

  it('filters the subjects by status from the column header', async () => {
    mockStudent();
    const user = userEvent.setup();
    renderLegajo();
    await user.click(await screen.findByRole('tab', { name: 'Académico' }));
    await screen.findByText('Gestión de Proyectos');

    await user.click(screen.getByRole('button', { name: 'Filtrar por Estado' }));
    await user.click(await screen.findByRole('checkbox', { name: /Desaprobada/ }));

    expect(screen.queryByText('Gestión de Proyectos')).not.toBeInTheDocument();
    expect(screen.getByText('Historia del Arte I')).toBeInTheDocument();
  });

  it('opens the grades of only the chosen subject from the expanded detail', async () => {
    const gradeRequests = mockStudent();
    const user = userEvent.setup();
    renderLegajo();
    await user.click(await screen.findByRole('tab', { name: 'Académico' }));
    await user.click((await screen.findAllByRole('button', { name: 'Ver detalle de la cursada' }))[1]);

    expect(screen.getByText('Titular Julia Ferrero · Adjunto Raúl Díaz')).toBeInTheDocument();
    expect(gradeRequests).toEqual([]);
    await user.click(screen.getByRole('button', { name: 'Ver notas →' }));

    expect(await screen.findByText('Parcial')).toBeInTheDocument();
    expect(screen.getByText('15/04/2026')).toBeInTheDocument();
    expect(screen.getByText('Desaprobada')).toBeInTheDocument();
    expect(gradeRequests).toEqual(['12']);
  });

  it('shows the empty state when the selected subject has no grades', async () => {
    mockStudent();
    const user = userEvent.setup();
    renderLegajo();

    await user.click(await screen.findByRole('tab', { name: 'Evaluación' }));

    expect(await screen.findByText('Sin notas cargadas')).toBeInTheDocument();
  });

  it('shows pending modules for a course enrollment', async () => {
    mockStudent({ programs: [], courses: [COURSE_ENROLLMENT] });
    const user = userEvent.setup();
    renderLegajo();

    await user.click(await screen.findByRole('tab', { name: 'Académico' }));

    expect(await screen.findByText('Módulos pendientes', { selector: 'div' })).toBeInTheDocument();
    expect(screen.getByText('Módulos pendientes · 1')).toBeInTheDocument();
  });

  it('shows a held course seat as pending payment with its deadline and both ways out', async () => {
    auth.roles = ['ADMINISTRATIVO'];
    mockStudent({ programs: [], courses: [{ ...COURSE_ENROLLMENT, status: 'WAITLISTED', paymentDueAt: '2026-11-08T12:00:00' }] });
    const user = userEvent.setup();
    renderLegajo();
    await user.click(await screen.findByRole('tab', { name: 'Académico' }));

    expect(await screen.findByText('Pendiente de pago.')).toBeInTheDocument();
    expect(screen.getByText(/reservado hasta el 08\/11\/2026 a las 12:00/)).toBeInTheDocument();
    await user.click(await screen.findByRole('button', { name: /Acciones del curso/ }));
    expect(await screen.findByRole('menuitem', { name: 'Cancelar reserva' })).toBeInTheDocument();
    await user.keyboard('{Escape}');
    server.use(
      http.get(`${API}/course-enrollments/:id/student-discounts`, () => HttpResponse.json([])),
      http.get(`${API}/students/:id/refunds`, () => HttpResponse.json([])),
      http.get(`${API}/students/:id/refund-eligibility`, () => new HttpResponse(null, { status: 404 })),
    );
    await user.click(screen.getByRole('button', { name: 'Ver lo que falta pagar' }));
    expect(screen.getByRole('tab', { name: 'Financiero' })).toHaveAttribute('aria-selected', 'true');
  });

  it('shows the empty state when the student has no enrollments', async () => {
    mockStudent({ programs: [] });
    const user = userEvent.setup();
    renderLegajo();

    await user.click(await screen.findByRole('tab', { name: 'Académico' }));

    expect(await screen.findByText('Sin inscripciones')).toBeInTheDocument();
  });

  it('offers a retry when the progress cannot be loaded', async () => {
    mockStudent();
    server.use(permissionsOf(() => auth.roles), http.get(`${API}/program-enrollments/4/progress`, () => HttpResponse.json({ message: 'boom' }, { status: 500 })));
    const user = userEvent.setup();
    renderLegajo();

    await user.click(await screen.findByRole('tab', { name: 'Académico' }));

    expect(await screen.findByText('No se pudo cargar el avance académico')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });
});
