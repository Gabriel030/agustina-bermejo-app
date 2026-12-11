import { afterEach, describe, expect, it } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { axe } from '@/test/axe';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { TabAlumnos } from './TabAlumnos';
import { rosterEntryFixture } from '@/test/fixtures/rosterEntries';
import { restoreViewport, useCompactViewport } from '@/test/compactViewport';

const API = 'http://localhost:8080';

const ROSTER = [
  rosterEntryFixture({ attendancePercent: 66.7 }, { countableAbsences: 4, remainingAbsences: 0, exceedsAbsenceLimit: true, absencePercent: 33.3 }),
  rosterEntryFixture({ enrollmentId: 2, studentId: 12, studentName: 'Benítez, Lucía', dni: '41222333', attendancePercent: 83.3 }, { countableAbsences: 2, remainingAbsences: 1 }),
  rosterEntryFixture({ enrollmentId: 3, studentId: 13, studentName: 'Cabrera, Julieta', dni: '42555666' }),
];

function mockRoster(body = ROSTER, status = 200) {
  server.use(
    http.get(`${API}/program-sections/5/roster`, () =>
      status === 200 ? HttpResponse.json(body) : new HttpResponse(null, { status }),
    ),
  );
}

function rowOf(name) {
  return screen.getByText(name).closest('tr');
}

afterEach(restoreViewport);

const ROSTER_WITH_REPEATERS = [
  rosterEntryFixture({ attemptNumber: 1 }),
  rosterEntryFixture({ enrollmentId: 2, studentId: 12, studentName: 'Benítez, Lucía', dni: '41222333', attemptNumber: 2 }),
  rosterEntryFixture({ enrollmentId: 3, studentId: 13, studentName: 'Cabrera, Julieta', dni: '42555666', attemptNumber: 3 }),
];

describe('TabAlumnos', () => {
  it('shows the cohort of each student in a program commission and Sin cohorte when there is none', async () => {
    mockRoster([
      rosterEntryFixture({ cohortCode: '2020-1C' }),
      rosterEntryFixture({ enrollmentId: 2, studentId: 12, studentName: 'Benítez, Lucía', dni: '41222333', cohortCode: null }),
    ]);
    renderWithProviders(<TabAlumnos type="PROGRAM" sectionId={5} />);

    await screen.findByText('Acosta, Joaquín');
    expect(within(rowOf('Acosta, Joaquín')).getByText('2020-1C')).toBeInTheDocument();
    expect(within(rowOf('Benítez, Lucía')).getByText('Sin cohorte')).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: /Cohorte/ })).toBeInTheDocument();
  });

  it('has no cohort column in a free course commission', async () => {
    server.use(http.get(`${API}/course-sections/5/roster`, () => HttpResponse.json([rosterEntryFixture()])));
    renderWithProviders(<TabAlumnos type="COURSE" sectionId={5} />);

    await screen.findByText('Acosta, Joaquín');
    expect(screen.queryByRole('columnheader', { name: /Cohorte/ })).not.toBeInTheDocument();
  });

  it('shows the student name as the card title on a compact viewport without repeating its column label', async () => {
    mockRoster();
    useCompactViewport();
    renderWithProviders(<TabAlumnos type="PROGRAM" sectionId={5} />);

    expect(await screen.findByText('Acosta, Joaquín')).toBeInTheDocument();
    expect(screen.queryByText('Alumno')).not.toBeInTheDocument();
    expect(screen.getAllByText('DNI').length).toBeGreaterThan(0);
  });

  it('shows the three stat cards and the graded risk per student', async () => {
    mockRoster();
    renderWithProviders(<TabAlumnos type="PROGRAM" sectionId={5} />);

    await screen.findByText('Acosta, Joaquín');
    const stat = (label) => screen.getByText(label).closest('div').parentElement;
    expect(within(stat('Inscriptos')).getByText('3')).toBeInTheDocument();
    expect(within(stat('En riesgo')).getByText('2')).toBeInTheDocument();
    expect(within(stat('Inasistencias acumuladas')).getByText('6')).toBeInTheDocument();

    expect(within(rowOf('Acosta, Joaquín')).getByText('4 de 3 inasistencias permitidas')).toBeInTheDocument();
    expect(within(rowOf('Acosta, Joaquín')).getByText('Superó el máximo')).toBeInTheDocument();
    expect(within(rowOf('Benítez, Lucía')).getByText('2 de 3 inasistencias permitidas')).toBeInTheDocument();
    expect(within(rowOf('Benítez, Lucía')).getByText('Queda 1 inasistencia')).toBeInTheDocument();
    expect(within(rowOf('Cabrera, Julieta')).getByText('0 de 3 inasistencias permitidas')).toBeInTheDocument();
    expect(within(rowOf('Cabrera, Julieta')).getByText('—')).toBeInTheDocument();
    expect(screen.getByText('Máximo de la comisión: 25% de las clases (3 de 12 dictadas)')).toBeInTheDocument();
  });

  it('shows only the absence count when the backend sends no allowance', async () => {
    mockRoster([rosterEntryFixture({}, { countableAbsences: 1, allowedAbsences: null, remainingAbsences: null, maxAbsencePercent: null, classesHeld: 0 })]);
    renderWithProviders(<TabAlumnos type="PROGRAM" sectionId={5} />);

    await screen.findByText('Acosta, Joaquín');
    expect(within(rowOf('Acosta, Joaquín')).getByText('1 inasistencia')).toBeInTheDocument();
    expect(screen.queryByText(/Máximo de la comisión/)).not.toBeInTheDocument();
  });

  it('filters by name or DNI and explains when nothing matches', async () => {
    mockRoster();
    const user = userEvent.setup();
    renderWithProviders(<TabAlumnos type="PROGRAM" sectionId={5} />);

    await screen.findByText('Acosta, Joaquín');
    await user.type(screen.getByPlaceholderText('Buscar por nombre o DNI'), '4155');
    expect(screen.queryByText('Acosta, Joaquín')).not.toBeInTheDocument();
    await user.clear(screen.getByPlaceholderText('Buscar por nombre o DNI'));
    await user.type(screen.getByPlaceholderText('Buscar por nombre o DNI'), 'zzz');
    expect(await screen.findByText('Ningún alumno coincide')).toBeInTheDocument();
  });

  it('shows the empty state when there are no enrolled students', async () => {
    mockRoster([]);
    renderWithProviders(<TabAlumnos type="PROGRAM" sectionId={5} />);

    expect(await screen.findByText('Todavía no hay alumnos inscriptos')).toBeInTheDocument();
  });

  it('shows the error state and retries', async () => {
    mockRoster([], 500);
    const user = userEvent.setup();
    renderWithProviders(<TabAlumnos type="PROGRAM" sectionId={5} />);

    expect(await screen.findByText('No pudimos cargar los alumnos')).toBeInTheDocument();
    mockRoster();
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));
    expect(await screen.findByText('Acosta, Joaquín')).toBeInTheDocument();
  });

  it('has no axe violations with data', async () => {
    mockRoster();
    const { container } = renderWithProviders(<TabAlumnos type="PROGRAM" sectionId={5} />);

    await screen.findByText('Acosta, Joaquín');
    expect(await axe(container)).toHaveNoViolations();
  });

  it('marks only repeaters and keeps the repeater count over the whole section', async () => {
    mockRoster(ROSTER_WITH_REPEATERS);
    renderWithProviders(<TabAlumnos type="PROGRAM" sectionId={5} />);

    await screen.findByText('Acosta, Joaquín');
    expect(within(rowOf('Acosta, Joaquín')).queryByRole('button', { name: /Recursa/ })).not.toBeInTheDocument();
    expect(within(rowOf('Benítez, Lucía')).getByRole('button', { name: /2\.º intento/ })).toBeInTheDocument();
    expect(within(rowOf('Cabrera, Julieta')).getByRole('button', { name: /3\.º intento/ })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Solo recursantes/ })).toHaveTextContent('2');
  });

  it('lists only repeaters when the filter is on and the count matches the list', async () => {
    const user = userEvent.setup();
    mockRoster(ROSTER_WITH_REPEATERS);
    renderWithProviders(<TabAlumnos type="PROGRAM" sectionId={5} />);

    await screen.findByText('Acosta, Joaquín');
    await user.click(screen.getByRole('button', { name: /Solo recursantes/ }));

    expect(screen.queryByText('Acosta, Joaquín')).not.toBeInTheDocument();
    expect(screen.getByText('Benítez, Lucía')).toBeInTheDocument();
    expect(screen.getByText('Cabrera, Julieta')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Solo recursantes/ })).toHaveTextContent('2');
  });

  it('explains there are no repeaters when the filter finds none', async () => {
    const user = userEvent.setup();
    mockRoster([rosterEntryFixture({ attemptNumber: 1 })]);
    renderWithProviders(<TabAlumnos type="PROGRAM" sectionId={5} />);

    await screen.findByText('Acosta, Joaquín');
    await user.click(screen.getByRole('button', { name: /Solo recursantes/ }));

    expect(screen.getByText('Ningún alumno recursa en esta comisión')).toBeInTheDocument();
  });
});
