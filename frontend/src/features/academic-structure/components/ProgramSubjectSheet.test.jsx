import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { errorBody } from '@/test/fixtures/errors';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ProgramSubjectSheet } from './ProgramSubjectSheet';

vi.mock('@/components/ui/toast-store', () => ({ toast: { success: vi.fn(), error: vi.fn() } }));
vi.setConfig({ testTimeout: 20000 });

const API = 'http://localhost:8080';
const SUBJECT = {
  id: 7, subjectName: 'Análisis Matemático', category: 'MANDATORY', curricularYear: 1, curricularTerm: 'SECOND', credits: 6, sortOrder: 2, electiveGroupId: null,
};
const OPEN_PLAN = { id: 3, locked: false, enrolledStudentCount: 0 };
const LOCKED_PLAN = { id: 3, locked: true, enrolledStudentCount: 42 };

function mount({ plan = OPEN_PLAN, permissions = [], onUpdate } = {}) {
  server.use(
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: permissions })),
    http.get(`${API}/elective-groups`, () => HttpResponse.json([])),
    http.get(`${API}/programs/9/elective-groups`, () => HttpResponse.json([])),
    http.put(`${API}/program-subjects/7`, onUpdate ?? (() => HttpResponse.json(SUBJECT))),
  );
  renderWithProviders(
    <ProgramSubjectSheet open onClose={vi.fn()} programSubject={SUBJECT} programId="9" plan={plan} totalYears={3} />,
  );
}

describe('ProgramSubjectSheet', () => {
  it('givenEditablePlan_whenChangingYear_thenOnlyChangedFieldIsSent', async () => {
    const sent = [];
    const onUpdate = vi.fn(async ({ request }) => {
      sent.push(await request.json());
      return HttpResponse.json(SUBJECT);
    });
    mount({ onUpdate });
    const user = userEvent.setup();

    const year = await screen.findByLabelText('Año');
    await user.clear(year);
    await user.type(year, '2');
    await user.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() => expect(onUpdate).toHaveBeenCalledTimes(1));
    expect(sent[0]).toEqual({ curricularYear: 2 });
  });

  it('givenNoChanges_whenOpened_thenSaveIsDisabled', async () => {
    mount();
    expect(await screen.findByRole('button', { name: 'Guardar' })).toBeDisabled();
  });

  it('givenLockedPlanAndNonDirector_whenOpened_thenFieldsAreReadOnlyWithReason', async () => {
    mount({ plan: LOCKED_PLAN });

    expect(await screen.findByText('Este plan tiene 42 alumnos matriculados.')).toBeInTheDocument();
    expect(screen.getByLabelText('Año')).toHaveAttribute('readonly');
    expect(screen.queryByRole('button', { name: 'Guardar' })).not.toBeInTheDocument();
    expect(await screen.findByText('Solo un Director puede corregir un plan con alumnos matriculados.')).toBeInTheDocument();
  });

  it('givenLockedPlanAndDirector_whenOpened_thenReasonIsNotShown', async () => {
    mount({ plan: LOCKED_PLAN, permissions: ['academicstructure.correct_locked_plan'] });

    await screen.findByText('Este plan tiene 42 alumnos matriculados.');
    await waitFor(() =>
      expect(screen.queryByText('Solo un Director puede corregir un plan con alumnos matriculados.')).not.toBeInTheDocument(),
    );
  });

  it('givenPlanLockedMeanwhile_whenSaving_thenMessageShownAndTypedValuesKept', async () => {
    mount({ onUpdate: () => HttpResponse.json(errorBody('CURRICULUM_PLAN_LOCKED'), { status: 409 }) });
    const user = userEvent.setup();

    const year = await screen.findByLabelText('Año');
    await user.clear(year);
    await user.type(year, '3');
    await user.click(screen.getByRole('button', { name: 'Guardar' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('El plan de estudios tiene alumnos matriculados');
    expect(screen.getByLabelText('Año')).toHaveValue(3);
  });
});

describe('ProgramSubjectSheet con plan con alumnos y permiso de corrección', () => {
  it('givenLockedPlanAndDirector_whenChangingYear_thenReviewImpactSendsSubjectChange', async () => {
    const sent = [];
    server.use(
      http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['academicstructure.correct_locked_plan'] })),
      http.get(`${API}/elective-groups`, () => HttpResponse.json([])),
      http.get(`${API}/programs/9/elective-groups`, () => HttpResponse.json([])),
      http.post(`${API}/curriculum-plans/3/corrections/preview`, async ({ request }) => {
        sent.push(await request.json());
        return HttpResponse.json({
          type: 'UPDATE_SUBJECT', hardens: true, fingerprint: 'fp-1', unchanged: 4,
          canNowEnroll: { count: 0, sample: [], all: [] }, nowFailing: { count: 0, sample: [], all: [] }, graduationBroken: { count: 0, sample: [], all: [] },
        });
      }),
    );
    renderWithProviders(<ProgramSubjectSheet open onClose={vi.fn()} programSubject={SUBJECT} programId="9" plan={LOCKED_PLAN} totalYears={3} />);
    const user = userEvent.setup();

    const year = await screen.findByLabelText('Año');
    await waitFor(() => expect(year).not.toHaveAttribute('readonly'));
    await user.clear(year);
    await user.type(year, '2');
    expect(screen.queryByRole('button', { name: 'Guardar' })).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Revisar impacto' }));
    await user.type(await screen.findByLabelText('Motivo (obligatorio)'), 'Error de carga de la resolución');
    await user.click(screen.getByRole('button', { name: 'Revisar impacto', hidden: false }));

    await waitFor(() => expect(sent).toHaveLength(1));
    expect(sent[0]).toEqual({ type: 'UPDATE_SUBJECT', targetId: 7, subjectChange: { curricularYear: 2 }, reason: 'Error de carga de la resolución' });
  });
});
