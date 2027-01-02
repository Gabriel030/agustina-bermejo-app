import { describe, expect, it, vi } from 'vitest';
import { errorBody } from '@/test/fixtures/errors';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PreceptorNuevoCiclo } from './PreceptorNuevoCiclo';
import { termFixture } from '@/test/fixtures/terms';
import { writeTabRole } from '@/lib/activeRole';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const API = 'http://localhost:8080';

function aCycle(extra = {}) {
  return {
    id: 16,
    status: 'DRAFT',
    termId: 7,
    termName: 'Ciclo lectivo 2027',
    programId: 9,
    programName: 'Enfermería',
    courseId: null,
    courseName: null,
    createdByName: 'Preceptor Demo',
    rejectionReason: null,
    ...extra,
  };
}

const EXISTING_SECTION = {
  id: 206,
  name: 'A',
  subjectName: 'Anatomía',
  capacity: 20,
  status: 'INACTIVE',
  pendingApproval: false,
  instructors: [{ name: 'Mariana Gómez', role: 'LEAD' }],
  slots: [{ dayOfWeek: 'SATURDAY', startTime: '08:00:00', endTime: '12:00:00', classroomId: 3, classroomName: 'Laboratorio 2' }],
};

function mockCatalog() {
  server.use(
    http.get(`${API}/terms`, () => HttpResponse.json([termFixture({ id: 7, description: 'Ciclo lectivo 2027' })])),
    http.get(`${API}/programs`, () => HttpResponse.json([{ id: 9, name: 'Enfermería' }])),
    http.get(`${API}/courses`, () => HttpResponse.json([])),
    http.get(`${API}/programs/9/subjects`, () =>
      HttpResponse.json([{ id: 1, subjectId: 120, subjectName: 'Anatomía' }]),
    ),
    http.get(`${API}/instructors`, () => HttpResponse.json([{ id: 5, name: 'Mariana Gómez' }])),
    http.get(`${API}/classrooms`, () =>
      HttpResponse.json([
        { id: 3, name: 'Laboratorio 2', capacity: 20, status: 'ACTIVE' },
        { id: 4, name: 'Sala de Prácticas', capacity: 18, status: 'ACTIVE' },
      ]),
    ),
  );
}

function mockExistingCycle(cycle = aCycle(), sections = [EXISTING_SECTION]) {
  server.use(
    http.get(`${API}/academic-offering-cycles/${cycle.id}`, () => HttpResponse.json(cycle)),
    http.get(`${API}/academic-offering-cycles/${cycle.id}/sections`, () => HttpResponse.json(sections)),
  );
}

function renderWizard(route = '/preceptor/oferta-academica/nuevo-ciclo') {
  return renderWithProviders(
    <Routes>
      <Route path="/preceptor/oferta-academica/nuevo-ciclo" element={<PreceptorNuevoCiclo />} />
    </Routes>,
    { route },
  );
}

async function openSectionForm(user) {
  await user.click(await screen.findByRole('button', { name: /Agregar comisión para Anatomía/ }));
  await user.type(screen.getByLabelText('Nombre / turno'), 'B');
  await user.selectOptions(screen.getByLabelText('Docente titular'), '5');
}

function mockCourseOpening(calls) {
  const record = (kind) => async ({ request }) => {
    calls.push([kind, await request.json()]);
  };
  server.use(
    http.get(`${API}/courses`, () =>
      HttpResponse.json([{ id: 10, name: 'Primeros auxilios', teachingMode: 'IN_PERSON', capacity: 18 }]),
    ),
    http.get(`${API}/courses/10/subjects`, () => HttpResponse.json([{ id: 4, courseId: 10, name: 'Vendajes', weeklyWorkload: 4, sortOrder: 1, periodType: null, evaluationSchemeId: null, gradePublicationCircuit: 'DIRECT', gradingRuleSetId: null, status: 'ACTIVE' }])),
    http.post(`${API}/academic-offering-cycles`, async (info) => {
      await record('cycle')(info);
      return HttpResponse.json(
        aCycle({
          programId: null, courseId: 10, courseName: 'Primeros auxilios', capacity: 18, teachingMode: 'IN_PERSON',
          createdAt: '2027-01-01T10:00:00', decidedAt: null, decidedByName: null, submittedAt: null, submittedByName: null,
          startDate: null, endDate: null, registrationStart: null, registrationEnd: null, sectionCount: 0,
        }),
        { status: 201 },
      );
    }),
    http.post(`${API}/academic-offering-cycles/16/sections`, async (info) => {
      await record('section')(info);
      return HttpResponse.json(206, { status: 201 });
    }),
    http.post(`${API}/course-sections/206/instructors`, async (info) => {
      await record('instructor')(info);
      return HttpResponse.json({ id: 1, instructorId: 5, instructorNombre: 'Mariana Gómez', role: 'LEAD', hoursPerWeek: 4, startAt: '2027-03-01T00:00:00Z', endAt: '2027-07-01T00:00:00Z' }, { status: 201 });
    }),
    http.post(`${API}/academic-offering-cycles/16/submit`, () => {
      calls.push(['submit']);
      return new HttpResponse(null, { status: 204 });
    }),
  );
}

async function fillCourseOpening(user) {
  await screen.findByRole('option', { name: 'Ciclo lectivo 2027' });
  await user.selectOptions(screen.getByLabelText('Período académico'), '7');
  await user.type(screen.getByLabelText('Nombre de la comisión'), 'Turno mañana');
  await user.selectOptions(screen.getByLabelText('Docente titular'), '5');
  await user.click(screen.getByRole('button', { name: 'Agregar horario' }));
  await user.selectOptions(screen.getByLabelText('Día'), 'SATURDAY');
  await user.selectOptions(screen.getByLabelText('Aula'), '3');
}

describe('PreceptorNuevoCiclo', () => {
  it('resumes a draft cycle from the URL showing the sections already created', async () => {
    mockCatalog();
    mockExistingCycle();
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?cicloId=16');

    expect(await screen.findByText('Mariana Gómez', { exact: false })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Ver resumen (1 comisión)' })).toBeEnabled();
  });

  it('shows the summary with weekdays in Spanish and goes back to the sections step', async () => {
    mockCatalog();
    mockExistingCycle();
    const user = userEvent.setup();
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?cicloId=16');

    await user.click(await screen.findByRole('button', { name: 'Ver resumen (1 comisión)' }));
    expect(await screen.findByText(/Sábado 08:00–12:00/)).toBeInTheDocument();
    expect(screen.queryByText(/SATURDAY/)).not.toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Volver a comisiones' }));
    expect(await screen.findByRole('button', { name: 'Ver resumen (1 comisión)' })).toBeInTheDocument();
  });

  it('uses the plural without accent when there are several sections', async () => {
    mockCatalog();
    mockExistingCycle(aCycle(), [EXISTING_SECTION, { ...EXISTING_SECTION, id: 207, name: 'B' }]);
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?cicloId=16');

    expect(await screen.findByRole('button', { name: 'Ver resumen (2 comisiones)' })).toBeInTheDocument();
    expect(screen.queryByText(/comisiónes/)).not.toBeInTheDocument();
  });

  it('shows the rejection reason while fixing a rejected cycle', async () => {
    mockCatalog();
    mockExistingCycle(aCycle({ status: 'REJECTED', rejectionReason: 'Falta la comisión del turno noche' }));
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?cicloId=16');

    expect(await screen.findByText('Falta la comisión del turno noche')).toBeInTheDocument();
  });

  it('does not let a cycle already sent for approval be edited', async () => {
    mockCatalog();
    mockExistingCycle(aCycle({ status: 'APPROVED' }));
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?cicloId=16');

    expect(await screen.findByText('Este ciclo ya fue enviado a aprobación y no se puede modificar.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Agregar comisión/ })).not.toBeInTheDocument();
  });

  it('warns when the section capacity exceeds the classroom capacity without calling the API', async () => {
    mockCatalog();
    mockExistingCycle();
    let posted = false;
    server.use(
      http.post(`${API}/academic-offering-cycles/16/sections`, () => {
        posted = true;
        return HttpResponse.json(300, { status: 201 });
      }),
    );
    const user = userEvent.setup();
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?cicloId=16');

    await openSectionForm(user);
    await user.type(screen.getByLabelText('Cupo'), '500');
    await user.selectOptions(screen.getByLabelText('Aula'), '4');
    await user.click(screen.getByRole('button', { name: 'Agregar comisión' }));

    expect(await screen.findByText('El cupo supera la capacidad del aula (18 lugares).')).toBeInTheDocument();
    expect(posted).toBe(false);
  });

  it('does not offer to open sections for a draft subject and explains why', async () => {
    mockCatalog();
    server.use(
      http.get(`${API}/programs/9/subjects`, () =>
        HttpResponse.json([
          { id: 1, subjectId: 120, subjectName: 'Anatomía', subjectStatus: 'ACTIVE' },
          { id: 2, subjectId: 121, subjectName: 'Fisiología', subjectStatus: 'DRAFT' },
        ]),
      ),
    );
    mockExistingCycle(aCycle(), []);
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?cicloId=16');

    expect(await screen.findByRole('button', { name: /Agregar comisión para Anatomía/ })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Agregar comisión para Fisiología/ })).not.toBeInTheDocument();
    expect(
      screen.getByText('La materia todavía es un borrador: el ADMIN tiene que aprobarla antes de abrir comisiones.'),
    ).toBeInTheDocument();
  });

  it('explains when the API rejects a section because the subject is still a draft', async () => {
    mockCatalog();
    mockExistingCycle();
    server.use(
      http.post(`${API}/academic-offering-cycles/16/sections`, () =>
        HttpResponse.json(errorBody('SUBJECT_NOT_OPENABLE_FOR_SECTIONS'), { status: 409 }),
      ),
    );
    const user = userEvent.setup();
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?cicloId=16');

    await openSectionForm(user);
    await user.type(screen.getByLabelText('Cupo'), '15');
    await user.selectOptions(screen.getByLabelText('Aula'), '3');
    await user.click(screen.getByRole('button', { name: 'Agregar comisión' }));

    expect(
      await screen.findByText('La materia todavía es un borrador: el ADMIN tiene que aprobarla antes de abrir comisiones.'),
    ).toBeInTheDocument();
  });

  it('sends no maxAbsencePercent when the section has no attendance limit', async () => {
    mockCatalog();
    mockExistingCycle();
    let body = null;
    server.use(
      http.post(`${API}/academic-offering-cycles/16/sections`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(errorBody('SECTION_SCHEDULE_CONFLICT'), { status: 409 });
      }),
    );
    const user = userEvent.setup();
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?cicloId=16');

    await openSectionForm(user);
    await user.type(screen.getByLabelText('Cupo'), '15');
    await user.selectOptions(screen.getByLabelText('Aula'), '3');
    await user.click(screen.getByRole('button', { name: 'Agregar comisión' }));

    await waitFor(() => expect(body).not.toBeNull());
    expect(body).not.toHaveProperty('maxAbsencePercent');
  });

  it('sends maxAbsencePercent as a number in points when the section has an attendance limit', async () => {
    mockCatalog();
    mockExistingCycle();
    let body = null;
    server.use(
      http.post(`${API}/academic-offering-cycles/16/sections`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(errorBody('SECTION_SCHEDULE_CONFLICT'), { status: 409 });
      }),
    );
    const user = userEvent.setup();
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?cicloId=16');

    await openSectionForm(user);
    await user.type(screen.getByLabelText('Cupo'), '15');
    await user.selectOptions(screen.getByLabelText('Aula'), '3');
    await user.click(screen.getByRole('radio', { name: 'Con límite de ausentismo' }));
    await user.type(screen.getByLabelText('Porcentaje máximo de ausentismo'), '25');
    expect(screen.getByText(/en 40 clases dictadas, desde la inasistencia número 11/)).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Agregar comisión' }));

    await waitFor(() => expect(body).not.toBeNull());
    expect(body.maxAbsencePercent).toBe(25);
  });

  it('blocks the section while the attendance limit is outside 0 to 100', async () => {
    mockCatalog();
    mockExistingCycle();
    const user = userEvent.setup();
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?cicloId=16');

    await openSectionForm(user);
    await user.click(screen.getByRole('radio', { name: 'Con límite de ausentismo' }));
    await user.type(screen.getByLabelText('Porcentaje máximo de ausentismo'), '120');

    expect(screen.getByText('Ingresá un valor entre 0 y 100.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Agregar comisión' })).toBeDisabled();
  });

  it('explains a classroom conflict reported by the API', async () => {
    mockCatalog();
    mockExistingCycle();
    server.use(
      http.post(`${API}/academic-offering-cycles/16/sections`, () =>
        HttpResponse.json(errorBody('SECTION_SCHEDULE_CONFLICT'), { status: 409 }),
      ),
    );
    const user = userEvent.setup();
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?cicloId=16');

    await openSectionForm(user);
    await user.type(screen.getByLabelText('Cupo'), '15');
    await user.selectOptions(screen.getByLabelText('Aula'), '3');
    await user.click(screen.getByRole('button', { name: 'Agregar comisión' }));

    expect(
      await screen.findByText('El aula ya está ocupada ese día y en ese horario durante este período.'),
    ).toBeInTheDocument();
  });

  it('explains how to resume when a cycle for that period is already in progress', async () => {
    mockCatalog();
    server.use(
      http.post(`${API}/academic-offering-cycles`, () =>
        HttpResponse.json(errorBody('CYCLE_ALREADY_IN_PROGRESS'), { status: 409 }),
      ),
    );
    const user = userEvent.setup();
    renderWizard();

    await screen.findByRole('option', { name: 'Ciclo lectivo 2027' });
    await user.selectOptions(screen.getByLabelText('Período académico'), '7');
    await screen.findByRole('option', { name: 'Enfermería' });
    await user.selectOptions(screen.getByLabelText('Carrera'), '9');
    await user.click(screen.getByRole('button', { name: 'Crear borrador y continuar' }));

    expect(
      await screen.findByText(/Ya hay un ciclo en construcción o en revisión para este período/),
    ).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Ir a la carrera' })).toHaveAttribute(
      'href',
      '/oferta-academica/carreras/9',
    );
  });

  it('opens a course edition from a single form and sends it to approval after reviewing it', async () => {
    mockCatalog();
    const calls = [];
    mockCourseOpening(calls);
    const user = userEvent.setup();
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?courseId=10');

    await fillCourseOpening(user);
    await user.click(screen.getByRole('button', { name: 'Revisar' }));
    expect(screen.getByText('Mariana Gómez · Sáb 08:00–12:00 · Laboratorio 2')).toBeInTheDocument();
    expect(calls).toEqual([]);
    await user.click(screen.getByRole('button', { name: 'Abrir comisión' }));

    await waitFor(() => expect(calls).toEqual([
      ['cycle', { termId: 7, courseId: 10, teachingMode: 'IN_PERSON', capacity: 18 }],
      ['section', { courseSubjectId: 4, name: 'Turno mañana', capacity: 18, slots: [{ classroomId: 3, dayOfWeek: 'SATURDAY', startTime: '08:00:00', endTime: '12:00:00' }] }],
      ['instructor', { instructorId: 5, role: 'LEAD' }],
      ['submit'],
    ]));
  });

  it('keeps the review blocked until at least one subject has instructor and schedule', async () => {
    mockCatalog();
    mockCourseOpening([]);
    const user = userEvent.setup();
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?courseId=10');

    await screen.findByRole('option', { name: 'Ciclo lectivo 2027' });
    await user.selectOptions(screen.getByLabelText('Período académico'), '7');
    await user.type(screen.getByLabelText('Nombre de la comisión'), 'Turno mañana');

    expect(screen.getByText('Cargá docente y horario en al menos una materia.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Revisar' })).toBeDisabled();
    expect(screen.getByLabelText('Cuota mensual')).toBeDisabled();
  });

  it('links to the incomplete draft when a section cannot be created', async () => {
    mockCatalog();
    mockCourseOpening([]);
    server.use(http.post(`${API}/academic-offering-cycles/16/sections`, () => HttpResponse.json({ code: 'SECTION_SCHEDULE_CONFLICT' }, { status: 409 })));
    const user = userEvent.setup();
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?courseId=10');

    await fillCourseOpening(user);
    await user.click(screen.getByRole('button', { name: 'Revisar' }));
    await user.click(screen.getByRole('button', { name: 'Abrir comisión' }));

    expect(await screen.findByRole('link', { name: 'Ver el borrador para retomarlo' })).toHaveAttribute('href', '/oferta-academica/cursos/10?comision=16');
    expect(screen.getByRole('button', { name: 'Abrir comisión' })).toBeDisabled();
  });

  it('assigns the chosen preceptors to every course section before sending it to approval', async () => {
    mockCatalog();
    const calls = [];
    mockExistingCycle(aCycle({ programId: null, courseId: 10, courseName: 'Primeros auxilios' }), [EXISTING_SECTION]);
    server.use(
      http.get(`${API}/courses/10/subjects`, () => HttpResponse.json([{ id: 4, courseId: 10, name: 'Anatomía', weeklyWorkload: 4, sortOrder: 1, periodType: null, evaluationSchemeId: null, gradePublicationCircuit: 'DIRECT', gradingRuleSetId: null, status: 'ACTIVE' }])),
      http.get(`${API}/me/permissions`, () =>
        HttpResponse.json({ permissionCodes: ['academicstructure.manage_offering_cycle', 'academicstructure.manage_preceptor_assignments'] }),
      ),
      http.get(`${API}/staff`, () => HttpResponse.json([{ id: 31, nombre: 'Marcela', apellido: 'Prueba', createdAt: '2027-01-01T10:00:00', dni: '30000000', email: 'marcela@ejemplo.test', lastAccessAt: null, roles: ['PRECEPTOR'], status: 'ACTIVE', telefono: null, username: 'marcela' }])),
      http.put(`${API}/preceptor-assignments/course-sections/206`, async ({ request }) => {
        calls.push(await request.json());
        return HttpResponse.json([]);
      }),
      http.post(`${API}/academic-offering-cycles/16/submit`, () => {
        calls.push('submit');
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderWizard('/preceptor/oferta-academica/nuevo-ciclo?cicloId=16');

    await user.click(await screen.findByRole('button', { name: 'Ver resumen (1 comisión)' }));
    await user.click(await screen.findByRole('button', { name: 'Buscar preceptor' }));
    await user.click(await screen.findByRole('option', { name: /Marcela Prueba/ }));
    await user.keyboard('{Escape}');
    await user.click(screen.getByRole('button', { name: 'Enviar a aprobación' }));

    await waitFor(() => expect(calls).toEqual([{ personIds: [31] }, 'submit']));
  });

  it.each([
    [['academicstructure.manage_offering_cycle'], '/oferta-academica/cursos/10'],
    [['academicstructure.manage_offering_cycle', 'academicstructure.manage_courses'], '/gestion-academica/cursos/10'],
  ])('takes a new role back to a course sheet it can open with %s', async (permissionCodes, href) => {
    writeTabRole('SECRETARIA');
    mockCatalog();
    server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })));
    renderWithProviders(
      <Routes>
        <Route path="/oferta-academica/nuevo-ciclo" element={<PreceptorNuevoCiclo />} />
      </Routes>,
      { route: '/oferta-academica/nuevo-ciclo?courseId=10' },
    );

    await waitFor(() => expect(screen.getByRole('link', { name: 'Curso' })).toHaveAttribute('href', href));
  });
});
