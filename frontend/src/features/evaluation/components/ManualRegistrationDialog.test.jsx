import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { ManualRegistrationDialog } from './ManualRegistrationDialog';

const API = 'http://localhost:8080';

function candidate(overrides = {}) {
  return {
    personId: 31,
    name: 'Zulema',
    lastname: 'Quintanilla',
    dni: '30111222',
    enrollmentKind: 'PROGRAM',
    programSectionEnrollmentId: 900,
    courseSectionEnrollmentId: null,
    programOrCourseName: 'Tecnicatura en Análisis de Sistemas',
    alreadyRegistered: false,
    ...overrides,
  };
}

function mockCandidates(items) {
  const queries = [];
  server.use(
    http.get(`${API}/exam-boards/6/manual-registration-candidates`, ({ request }) => {
      queries.push(new URL(request.url).searchParams.get('query'));
      return HttpResponse.json({ items, page: 0, size: 25, totalElements: items.length });
    }),
  );
  return queries;
}

function renderDialog(props = {}) {
  const onSubmit = vi.fn().mockResolvedValue(true);
  const user = userEvent.setup();
  renderWithProviders(<ManualRegistrationDialog boardId="6" open onClose={() => {}} onSubmit={onSubmit} submitting={false} error={null} {...props} />);
  return { user, onSubmit };
}

async function pickStudent(user, term = 'Quin') {
  await user.type(screen.getByLabelText(/Alumno/), term);
  await user.click(await screen.findByRole('button', { name: /Elegir a Quintanilla, Zulema/ }));
}

describe('ManualRegistrationDialog', () => {
  it('given one typed character, then it does not search', async () => {
    const queries = mockCandidates([candidate()]);
    const { user } = renderDialog();

    await user.type(screen.getByLabelText(/Alumno/), 'Q');
    await new Promise((resolve) => setTimeout(resolve, 450));

    expect(queries).toEqual([]);
    expect(screen.queryByRole('list', { name: 'Alumnos encontrados' })).not.toBeInTheDocument();
  });

  it('given two characters, then it lists the matches with their program', async () => {
    mockCandidates([candidate()]);
    const { user } = renderDialog();

    await user.type(screen.getByLabelText(/Alumno/), 'Quin');

    expect(await screen.findByText('DNI 30111222 · Tecnicatura en Análisis de Sistemas')).toBeInTheDocument();
  });

  it('given a student already registered, then the row is disabled and says Ya inscripto', async () => {
    mockCandidates([candidate({ alreadyRegistered: true })]);
    const { user } = renderDialog();

    await user.type(screen.getByLabelText(/Alumno/), 'Quin');

    expect(await screen.findByRole('button', { name: /Elegir a Quintanilla, Zulema/ })).toBeDisabled();
    expect(screen.getByText('Ya inscripto')).toBeInTheDocument();
  });

  it('given no matches, then it says there are no students', async () => {
    mockCandidates([]);
    const { user } = renderDialog();

    await user.type(screen.getByLabelText(/Alumno/), 'Zzz');

    expect(await screen.findByText('No encontramos alumnos con ese nombre o DNI.')).toBeInTheDocument();
  });

  it('given the search fails, then it shows an error', async () => {
    server.use(http.get(`${API}/exam-boards/6/manual-registration-candidates`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    const { user } = renderDialog();

    await user.type(screen.getByLabelText(/Alumno/), 'Quin');

    expect(await screen.findByText('No pudimos buscar alumnos. Probá de nuevo.')).toBeInTheDocument();
  });

  it('given no student, when submitting, then it asks to pick one and does not submit', async () => {
    const { user, onSubmit } = renderDialog();

    await user.type(screen.getByLabelText(/Motivo/), 'Fuera de término');
    await user.click(screen.getByRole('button', { name: 'Inscribir' }));

    expect(await screen.findByText('Elegí al alumno que querés inscribir.')).toBeInTheDocument();
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it('given a student but no reason, when submitting, then it asks for the reason', async () => {
    mockCandidates([candidate()]);
    const { user, onSubmit } = renderDialog();

    await pickStudent(user);
    await user.click(screen.getByRole('button', { name: 'Inscribir' }));

    expect(await screen.findByText('Escribí el motivo para poder inscribir.')).toBeInTheDocument();
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it('given a blank reason made of spaces, then it is still required', async () => {
    mockCandidates([candidate()]);
    const { user, onSubmit } = renderDialog();

    await pickStudent(user);
    await user.type(screen.getByLabelText(/Motivo/), '   ');
    await user.click(screen.getByRole('button', { name: 'Inscribir' }));

    expect(await screen.findByText('Escribí el motivo para poder inscribir.')).toBeInTheDocument();
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it('given a program student and skipped checks, when submitting, then the payload uses the program enrollment', async () => {
    mockCandidates([candidate()]);
    const { user, onSubmit } = renderDialog();

    await pickStudent(user);
    expect(screen.getByText('Quintanilla, Zulema')).toBeInTheDocument();
    await user.click(screen.getByRole('checkbox', { name: /Correlativas/ }));
    expect(screen.getByText('Se omitirán: Correlativas.')).toBeInTheDocument();
    await user.click(screen.getByRole('checkbox', { name: /Ventana de inscripción/ }));
    await user.type(screen.getByLabelText(/Motivo/), '  Presentó la constancia fuera de término ');
    await user.click(screen.getByRole('button', { name: 'Inscribir' }));

    expect(onSubmit).toHaveBeenCalledWith({
      programSectionEnrollmentId: 900,
      reason: 'Presentó la constancia fuera de término',
      skippedChecks: ['PREREQUISITES', 'REGISTRATION_WINDOW'],
    });
  });

  it('given a course student, when submitting, then the payload uses the course enrollment', async () => {
    mockCandidates([candidate({ enrollmentKind: 'COURSE', programSectionEnrollmentId: null, courseSectionEnrollmentId: 7, programOrCourseName: 'Curso de Oratoria' })]);
    const { user, onSubmit } = renderDialog();

    await pickStudent(user);
    await user.type(screen.getByLabelText(/Motivo/), 'Motivo');
    await user.click(screen.getByRole('button', { name: 'Inscribir' }));

    expect(onSubmit).toHaveBeenCalledWith({ courseSectionEnrollmentId: 7, reason: 'Motivo', skippedChecks: [] });
  });

  it('given a chosen student, when changing it, then the search field comes back', async () => {
    mockCandidates([candidate()]);
    const { user } = renderDialog();

    await pickStudent(user);
    await user.click(screen.getByRole('button', { name: 'Cambiar alumno' }));

    expect(screen.getByLabelText(/Alumno/)).toHaveValue('');
  });

  it('given debt and attempts, then they are always controlled and cannot be skipped', () => {
    renderDialog();

    expect(screen.getAllByText('Siempre se controla.')).toHaveLength(2);
    expect(screen.queryByRole('checkbox', { name: /Deuda/ })).not.toBeInTheDocument();
  });

  it('given a server error, then the translated message is shown', () => {
    renderDialog({ error: Object.assign(new Error('x'), { code: 'EXAM_BOARD_REGISTRATION_WINDOW_CLOSED', status: 409 }) });

    expect(screen.getByRole('alert')).toHaveTextContent('Ya no se puede inscribir a esta mesa de examen.');
  });
});
