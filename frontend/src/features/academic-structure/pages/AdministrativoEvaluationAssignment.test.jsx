import { describe, expect, it } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { AdministrativoEvaluationAssignment } from './AdministrativoEvaluationAssignment';
import {
  assignmentItemFixture,
  assignmentResponseFixture,
  evaluationSchemeFixture,
} from '@/test/fixtures/subjectEvaluationAssignment';

const API = 'http://localhost:8080';
const ROUTE = '/administrativo/gestion-academica/asignar-evaluacion?seleccion=1,2,3';
const PREVIEW_PATH = `${API}/subjects/evaluation-scheme-assignments/preview`;
const ASSIGN_PATH = `${API}/subjects/evaluation-scheme-assignments`;
const PROMOTIONAL_SCHEME_ID = 10;

const SCHEMES = [
  evaluationSchemeFixture({ id: PROMOTIONAL_SCHEME_ID, name: 'Promocional · 2 parciales', examCountExpected: 2 }),
  evaluationSchemeFixture({
    id: 11,
    name: 'Final obligatorio · 3 parciales',
    examCountExpected: 3,
    promotionMinGrade: null,
    hasFinal: true,
    inUse: false,
  }),
];

const MIXED_PREVIEW_ITEMS = [
  assignmentItemFixture({ subjectId: 1, subjectName: 'Matemática I', status: 'ASSIGNABLE' }),
  assignmentItemFixture({
    subjectId: 2,
    subjectName: 'Física I',
    status: 'BLOCKED',
    reason: 'SECTIONS_CLOSED',
  }),
  assignmentItemFixture({
    subjectId: 3,
    subjectName: 'Química I',
    status: 'BLOCKED',
    reason: 'INCOMPATIBLE_GRADES',
    hasLoadedGrades: true,
    loadedExamCount: 3,
  }),
];

function serveSchemes() {
  server.use(http.get(`${API}/evaluation-schemes`, () => HttpResponse.json(SCHEMES)));
}

function servePermissions(permissionCodes) {
  server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })));
}

const ASSIGNMENT_PERMISSION_CODES = ['academicstructure.assign_subject_evaluation_scheme'];

function servePreview(items, onRequest = () => {}) {
  server.use(
    http.post(PREVIEW_PATH, async ({ request }) => {
      const body = await request.json();
      onRequest(body);
      return HttpResponse.json(assignmentResponseFixture({ evaluationSchemeId: body.evaluationSchemeId, items }));
    }),
  );
}

function serveAssignment(respond) {
  server.use(
    http.post(ASSIGN_PATH, async ({ request }) => {
      const body = await request.json();
      return respond(body);
    }),
  );
}

async function chooseSchemeAndReview(user, schemeId = PROMOTIONAL_SCHEME_ID) {
  await user.selectOptions(await screen.findByLabelText('Esquema de evaluación'), String(schemeId));
  await user.click(screen.getByRole('button', { name: 'Revisar' }));
}

function rowOf(name) {
  return screen.getByText(name).closest('tr');
}

describe('AdministrativoEvaluationAssignment', () => {
  it('shows the count of selected subjects and the detail of the chosen scheme', async () => {
    serveSchemes();
    servePermissions(ASSIGNMENT_PERMISSION_CODES);
    const user = userEvent.setup();
    renderWithProviders(<AdministrativoEvaluationAssignment />, { route: ROUTE });

    expect(await screen.findByText('3 materias seleccionadas')).toBeInTheDocument();
    await user.selectOptions(screen.getByLabelText('Esquema de evaluación'), String(PROMOTIONAL_SCHEME_ID));

    expect(screen.getByText('Régimen').nextElementSibling).toHaveTextContent('Promocional');
    expect(screen.getByText('Parciales').nextElementSibling).toHaveTextContent('2');
  });

  it('explains why Revisar stays disabled until a scheme is chosen', async () => {
    serveSchemes();
    servePermissions(ASSIGNMENT_PERMISSION_CODES);
    renderWithProviders(<AdministrativoEvaluationAssignment />, { route: ROUTE });

    expect(await screen.findByRole('button', { name: 'Revisar' })).toBeDisabled();
    expect(screen.getByText('Elegí un esquema para continuar.')).toBeInTheDocument();
  });

  it('previews the subjects that can be assigned and the blocked ones with the reason of each block', async () => {
    serveSchemes();
    servePermissions(ASSIGNMENT_PERMISSION_CODES);
    servePreview(MIXED_PREVIEW_ITEMS);
    const user = userEvent.setup();
    renderWithProviders(<AdministrativoEvaluationAssignment />, { route: ROUTE });

    await chooseSchemeAndReview(user);

    expect(await screen.findByText('Se asigna «Promocional · 2 parciales» a 1 de 3 materias')).toBeInTheDocument();
    expect(within(rowOf('Matemática I')).getByText('Sin evaluación → 2 parciales')).toBeInTheDocument();
    expect(within(rowOf('Física I')).getByText('Cursada cerrada')).toBeInTheDocument();
    expect(within(rowOf('Química I')).getByText('Notas incompatibles')).toBeInTheDocument();
    expect(screen.getByText('Tiene 3 parciales cargados y el esquema nuevo admite 2.')).toBeInTheDocument();
  });

  it('sends only the assignable subjects and reports the blocked ones as unchanged after assigning', async () => {
    serveSchemes();
    servePermissions(ASSIGNMENT_PERMISSION_CODES);
    servePreview(MIXED_PREVIEW_ITEMS);
    const sentSubjectIds = [];
    serveAssignment((body) => {
      sentSubjectIds.push(...body.subjectIds);
      return HttpResponse.json(
        assignmentResponseFixture({
          evaluationSchemeId: body.evaluationSchemeId,
          items: [assignmentItemFixture({ subjectId: 1, subjectName: 'Matemática I', status: 'ASSIGNED' })],
        }),
      );
    });
    const user = userEvent.setup();
    renderWithProviders(<AdministrativoEvaluationAssignment />, { route: ROUTE });
    await chooseSchemeAndReview(user);

    await user.click(await screen.findByRole('button', { name: 'Asignar a 1 materia' }));

    expect(await screen.findByText('Evaluación asignada a 1 materia')).toBeInTheDocument();
    expect(screen.getByText('2 materias quedaron sin cambios')).toBeInTheDocument();
    expect(sentSubjectIds).toEqual([1]);
  });

  it('shows a partial result when a subject changes while confirming', async () => {
    serveSchemes();
    servePermissions(ASSIGNMENT_PERMISSION_CODES);
    servePreview([
      assignmentItemFixture({ subjectId: 1, subjectName: 'Matemática I' }),
      assignmentItemFixture({ subjectId: 2, subjectName: 'Física I' }),
    ]);
    serveAssignment((body) =>
      HttpResponse.json(
        assignmentResponseFixture({
          evaluationSchemeId: body.evaluationSchemeId,
          items: [
            assignmentItemFixture({ subjectId: 1, subjectName: 'Matemática I', status: 'ASSIGNED' }),
            assignmentItemFixture({ subjectId: 2, subjectName: 'Física I', status: 'BLOCKED', reason: 'SECTIONS_CLOSED' }),
          ],
        }),
      ),
    );
    const user = userEvent.setup();
    renderWithProviders(<AdministrativoEvaluationAssignment />, { route: ROUTE });
    await chooseSchemeAndReview(user);

    await user.click(await screen.findByRole('button', { name: 'Asignar a 2 materias' }));

    expect(await screen.findByText('Evaluación asignada a 1 materia')).toBeInTheDocument();
    expect(screen.getByText('1 materia cambió mientras confirmabas')).toBeInTheDocument();
    expect(within(rowOf('Física I')).getByText('Cursada cerrada')).toBeInTheDocument();
  });

  it('offers a single retry after a failed assignment and assigns on the second try', async () => {
    serveSchemes();
    servePermissions(ASSIGNMENT_PERMISSION_CODES);
    servePreview([assignmentItemFixture({ subjectId: 1, subjectName: 'Matemática I' })]);
    let attempts = 0;
    serveAssignment((body) => {
      attempts += 1;
      if (attempts === 1) {
        return HttpResponse.json(
          { code: 'ILLEGAL_STATE', requestId: 'req-test-0001', retryable: false, violations: [] },
          { status: 409 },
        );
      }
      return HttpResponse.json(
        assignmentResponseFixture({
          evaluationSchemeId: body.evaluationSchemeId,
          items: [assignmentItemFixture({ subjectId: 1, subjectName: 'Matemática I', status: 'ASSIGNED' })],
        }),
      );
    });
    const user = userEvent.setup();
    renderWithProviders(<AdministrativoEvaluationAssignment />, { route: ROUTE });
    await chooseSchemeAndReview(user);

    await user.click(await screen.findByRole('button', { name: 'Asignar a 1 materia' }));

    expect(await screen.findByText('No pudimos asignar la evaluación')).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: 'Reintentar asignación' })).toHaveLength(1);

    await user.click(screen.getByRole('button', { name: 'Reintentar asignación' }));

    expect(await screen.findByText('Evaluación asignada a 1 materia')).toBeInTheDocument();
    expect(attempts).toBe(2);
  });

  it('shows the forbidden state without the permission and never asks for a preview', async () => {
    serveSchemes();
    servePermissions([]);
    let previewRequested = false;
    servePreview([], () => {
      previewRequested = true;
    });
    renderWithProviders(<AdministrativoEvaluationAssignment />, { route: ROUTE });

    expect(await screen.findByText('No tenés permiso para asignar evaluación')).toBeInTheDocument();
    expect(screen.getByText('Solo Dirección y Administración definen la evaluación de las materias.')).toBeInTheDocument();
    expect(previewRequested).toBe(false);
  });

  it('asks to choose subjects first when the query string has no selection', async () => {
    serveSchemes();
    servePermissions(ASSIGNMENT_PERMISSION_CODES);
    renderWithProviders(<AdministrativoEvaluationAssignment />, { route: '/administrativo/gestion-academica/asignar-evaluacion' });

    expect(await screen.findByText('Elegí materias en el banco para asignarles una evaluación.')).toBeInTheDocument();
  });
});
