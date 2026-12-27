import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { prerequisiteHistoryPage } from '@/test/mocks/prerequisiteAuditHandlers';
import { PanelCorrelativas } from './PanelCorrelativas';

vi.setConfig({ testTimeout: 20000 });

const API = 'http://localhost:8080';
const LOCKED_PLAN = { id: 3, locked: true, enrolledStudentCount: 42 };
const PERMISSIONS = ['academicstructure.manage_programs', 'academicstructure.correct_locked_plan'];
const PREREQUISITE = {
  id: 900, prerequisiteProgramSubjectId: 134, prerequisiteSubjectCode: 'S001', prerequisiteSubjectName: 'Anatomía',
  requirementType: 'APPROVED', examRequirementType: 'APPROVED', promotionRequirementType: 'APPROVED', minGrade: 4, notes: 'Previa obligatoria',
};
const PREVIEW = {
  type: 'REMOVE_PREREQUISITE', hardens: false, fingerprint: 'fp-1', unchanged: 4,
  canNowEnroll: { count: 0, sample: [], all: [] }, nowFailing: { count: 0, sample: [], all: [] }, graduationBroken: { count: 0, sample: [], all: [] },
};

function mount({ permissionCodes, onPreview = vi.fn(async () => HttpResponse.json(PREVIEW)) }) {
  server.use(
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })),
    http.get(`${API}/program-subjects/135/prerequisite-history`, () => HttpResponse.json(prerequisiteHistoryPage([]))),
    http.get(`${API}/program-subjects/135/prerequisites`, () => HttpResponse.json([PREREQUISITE])),
    http.get(`${API}/program-subjects/135/corequisites`, () => HttpResponse.json([])),
    http.post(`${API}/curriculum-plans/3/corrections/preview`, onPreview),
  );
  renderWithProviders(
    <PanelCorrelativas open onClose={() => {}} programId="9" planId={3} plan={LOCKED_PLAN} programSubjectId={135} subjectName="Fisiología" />,
  );
  return onPreview;
}

describe('PanelCorrelativas con plan con alumnos', () => {
  it('givenLockedPlanAndDirector_whenRemovingPrerequisite_thenPreviewIsRequestedWithPrerequisiteId', async () => {
    const sent = [];
    const onPreview = vi.fn(async ({ request }) => {
      sent.push(await request.json());
      return HttpResponse.json(PREVIEW);
    });
    mount({ permissionCodes: PERMISSIONS, onPreview });
    const user = userEvent.setup();

    await user.click(await screen.findByRole('button', { name: 'Quitar correlativa Anatomía' }));
    await user.type(await screen.findByLabelText('Motivo (obligatorio)'), 'Estaba duplicada en la resolución');
    await user.click(screen.getByRole('button', { name: 'Revisar impacto' }));

    await waitFor(() => expect(onPreview).toHaveBeenCalledTimes(1));
    expect(sent[0]).toEqual({ type: 'REMOVE_PREREQUISITE', targetId: 900, reason: 'Estaba duplicada en la resolución' });
  });

  it('givenLockedPlanAndNonDirector_whenOpened_thenNoRemoveNorAddActionsAndReasonShown', async () => {
    mount({ permissionCodes: ['academicstructure.manage_programs'] });

    expect(await screen.findByText('Este plan tiene alumnos matriculados. Solo un Director puede corregirlo.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Quitar correlativa Anatomía' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Agregar correlativa…' })).not.toBeInTheDocument();
  });
});
