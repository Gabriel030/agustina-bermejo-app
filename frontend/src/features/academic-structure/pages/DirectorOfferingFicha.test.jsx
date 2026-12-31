import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { errorBody } from '@/test/fixtures/errors';
import { takeContractDeviations } from '@/test/contract/withContract';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PreceptorDetalleCarrera } from './PreceptorDetalleCarrera';
import { CourseSheetPage } from './CourseSheetPage';

vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: { roles: ['DIRECTOR'] } }) }));

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const API = 'http://localhost:8080';
const PROGRAM = { id: 6, name: 'Gestión Ambiental', totalYears: 3, totalHoursRequired: 1800, status: 'ACTIVE', visibleInCatalog: true };
const COURSE = {
  id: 10, name: 'Fotografía', durationMonths: 4, capacity: 25, price: { amount: '15000', currency: 'ARS' }, status: 'ACTIVE',
  teachingMode: 'IN_PERSON', schedule: 'Martes 18:00', durationHours: 48,
  registrationStart: '2027-02-01T09:00:00', registrationEnd: '2027-03-05T18:00:00',
};

let programBodies;
let regimeBodies;
let courseBodies;

beforeEach(() => {
  programBodies = [];
  regimeBodies = [];
  courseBodies = [];
  let program = PROGRAM;
  let regime = { programId: 6, regime: 'PER_CLASS' };
  server.use(
    http.get(`${API}/me/permissions`, () =>
      HttpResponse.json({ permissionCodes: ['academicstructure.manage_programs', 'academicstructure.manage_courses'] })),
    http.get(`${API}/programs/6`, () => HttpResponse.json(program)),
    http.put(`${API}/programs/6`, async ({ request }) => {
      const body = await request.json();
      programBodies.push(body);
      program = { ...program, ...Object.fromEntries(Object.entries(body).filter(([, value]) => value !== null)) };
      return HttpResponse.json(program);
    }),
    http.get(`${API}/programs/6/attendance-regime`, () => HttpResponse.json(regime)),
    http.put(`${API}/programs/6/attendance-regime`, async ({ request }) => {
      const body = await request.json();
      regimeBodies.push(body);
      regime = { programId: 6, ...body };
      return HttpResponse.json(regime);
    }),
    http.get(`${API}/programs/6/curriculum-plans`, () => HttpResponse.json([])),
    http.get(`${API}/programs/6/cohorts`, () => HttpResponse.json([])),
    http.get(`${API}/courses/10`, () => HttpResponse.json(COURSE)),
    http.put(`${API}/courses/10`, async ({ request }) => {
      const body = await request.json();
      courseBodies.push(body);
      return HttpResponse.json({ ...COURSE, ...body });
    }),
    http.get(`${API}/courses/10/subjects`, () => HttpResponse.json([])),
    http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json([])),
  );
});

function renderProgram(role = 'director') {
  return renderWithProviders(
    <Routes>
      <Route path="/:role/oferta-academica/carreras/:programaId" element={<PreceptorDetalleCarrera />} />
    </Routes>,
    { route: `/${role}/oferta-academica/carreras/6` },
  );
}

function renderCourse() {
  return renderWithProviders(
    <Routes>
      <Route path="/:role/oferta-academica/cursos/:cursoId" element={<CourseSheetPage />} />
    </Routes>,
    { route: '/director/oferta-academica/cursos/10' },
  );
}

async function startEditing(user) {
  await user.click(await screen.findByRole('button', { name: 'Editar' }));
}

async function changeHoursAndRegime(user) {
  await startEditing(user);
  const hours = screen.getByLabelText('Horas requeridas');
  await user.clear(hours);
  await user.type(hours, '1950');
  await user.click(await screen.findByRole('radio', { name: /Por hora cátedra/ }));
  await user.type(screen.getByLabelText(/Duración de la hora cátedra/), '40');
  await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
}

async function confirm(user) {
  await user.click(screen.getByRole('button', { name: 'Siguiente' }));
  await user.click(screen.getByRole('button', { name: 'Aplicar cambios' }));
}

describe('director offering record', () => {
  it('showsTheConfigurationReadOnlyUntilEditIsPressed', async () => {
    renderProgram();

    expect(await screen.findByText('Por clase')).toBeInTheDocument();
    expect(screen.getByText('1800')).toBeInTheDocument();
    expect(screen.queryByRole('textbox')).not.toBeInTheDocument();
    expect(screen.queryByRole('radio')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Revisar cambios' })).not.toBeInTheDocument();
  });

  it('appliesDataAndRegimeAfterReviewingTodayAndNewValues', async () => {
    const user = userEvent.setup();
    renderProgram();
    await changeHoursAndRegime(user);

    const hours = within(screen.getByRole('group', { name: 'Horas requeridas' }));
    expect(hours.getByText('+150')).toBeInTheDocument();
    expect(programBodies).toHaveLength(0);
    await confirm(user);

    expect(await screen.findByRole('button', { name: 'Editar' })).toBeInTheDocument();
    expect(programBodies[0]).toMatchObject({ name: 'Gestión Ambiental', totalHoursRequired: 1950 });
    expect(regimeBodies).toEqual([{ regime: 'PER_HOUR', classHourMinutes: 40 }]);
  });

  it('reportsThatTheRegimeFailedWhileTheDataWasSaved', async () => {
    server.use(http.put(`${API}/programs/6/attendance-regime`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    const user = userEvent.setup();
    renderProgram();
    await changeHoursAndRegime(user);
    await confirm(user);

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('No pudimos aplicar el régimen de asistencia');
    expect(alert).toHaveTextContent('Lo demás sí quedó aplicado.');
    expect(programBodies).toHaveLength(1);
  });

  it('reportsThatTheDataFailedWhileTheRegimeWasSaved', async () => {
    server.use(http.put(`${API}/programs/6`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    const user = userEvent.setup();
    renderProgram();
    await changeHoursAndRegime(user);
    await confirm(user);

    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos aplicar los datos de la carrera');
    expect(regimeBodies).toHaveLength(1);
  });

  it('blocksTheReviewWhenTheClassHourIsMissing', async () => {
    const user = userEvent.setup();
    renderProgram();
    await startEditing(user);
    await user.click(await screen.findByRole('radio', { name: /Por hora cátedra/ }));

    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toBeDisabled();
  });

  it('asksBeforeLeavingTheEditionWithPendingChanges', async () => {
    const user = userEvent.setup();
    renderProgram();
    await startEditing(user);
    await user.type(screen.getByLabelText('Nombre'), ' II');
    await user.click(screen.getByRole('button', { name: 'Salir de la edición' }));
    await user.click(await screen.findByRole('button', { name: 'Descartar y salir' }));

    expect(screen.queryByRole('textbox')).not.toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Gestión Ambiental' })).toBeInTheDocument();
  });

  it('keepsThePreceptorInReadOnly', async () => {
    renderProgram('preceptor');

    expect(await screen.findByRole('heading', { name: 'Gestión Ambiental' })).toBeInTheDocument();
    expect(screen.getAllByText('Solo lectura').length).toBeGreaterThan(0);
    expect(screen.queryByRole('button', { name: 'Editar' })).not.toBeInTheDocument();
  });

  it('appliesCourseChangesFromTheSameRecord', async () => {
    const user = userEvent.setup();
    renderCourse();
    await startEditing(user);
    const capacity = screen.getByLabelText('Cupo del curso');
    await user.clear(capacity);
    await user.type(capacity, '30');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await confirm(user);

    expect(await screen.findByRole('button', { name: 'Editar' })).toBeInTheDocument();
    expect(courseBodies[0]).toMatchObject({ capacity: 30, price: { amount: '15000', currency: 'ARS' } });
    const violations = takeContractDeviations().flatMap((deviation) => deviation.violations);
    expect(violations.filter((violation) => !violation.includes('/registration'))).toEqual([]);
  });

  it('letsTheDirectorUploadTheImageFromBothRecords', async () => {
    const program = renderProgram();
    expect(await screen.findByRole('button', { name: 'Subir imagen' })).toBeInTheDocument();
    program.unmount();

    renderCourse();
    expect(await screen.findByRole('button', { name: 'Subir imagen' })).toBeInTheDocument();
  });

  it('showsThePreceptorTheImageWithoutOfferingToChangeIt', async () => {
    server.use(
      http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: [] })),
      http.get(`${API}/programs/6`, () => HttpResponse.json({ ...PROGRAM, imageUrl: '/public/offering-images/program.jpg' })),
    );
    renderProgram('preceptor');

    expect(await screen.findByTestId('offering-image')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Cambiar imagen' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Quitar' })).not.toBeInTheDocument();
  });
});
