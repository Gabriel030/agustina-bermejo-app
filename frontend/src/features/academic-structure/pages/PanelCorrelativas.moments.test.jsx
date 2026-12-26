import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PanelCorrelativas } from './PanelCorrelativas';
import {
  bulkPrerequisiteResult,
  prerequisiteHistoryEntry,
  prerequisiteHistoryPage,
} from '@/test/mocks/prerequisiteAuditHandlers';

const API = 'http://localhost:8080';
const MANAGE = ['academicstructure.manage_programs'];

const PLAN = [
  { id: 134, subjectCode: 'S001', subjectName: 'Anatomía', curricularYear: 1, status: 'ACTIVE' },
  { id: 135, subjectCode: 'S003', subjectName: 'Fisiología', curricularYear: 2, status: 'ACTIVE' },
  { id: 136, subjectCode: 'S004', subjectName: 'Bioquímica', curricularYear: 1, status: 'ACTIVE' },
];

const PREREQUISITE = {
  id: 900,
  prerequisiteProgramSubjectId: 134,
  prerequisiteSubjectCode: 'S001',
  prerequisiteSubjectName: 'Anatomía',
  requirementType: 'APPROVED',
  examRequirementType: 'APPROVED',
  promotionRequirementType: 'APPROVED',
  minGrade: 4,
  notes: 'Previa obligatoria',
};

function mockPanel({ permissionCodes = MANAGE, prerequisites = [PREREQUISITE], history, onUpdate } = {}) {
  server.use(
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })),
    http.get(`${API}/program-subjects/135/prerequisite-history`, () =>
      HttpResponse.json(history ?? prerequisiteHistoryPage([])),
    ),
    http.get(`${API}/programs/9/subjects`, () => HttpResponse.json(PLAN)),
    http.get(`${API}/program-subjects/135/prerequisites`, () => HttpResponse.json(prerequisites)),
    http.get(`${API}/program-subjects/135/corequisites`, () => HttpResponse.json([])),
    http.put(`${API}/program-subjects/prerequisites/:id/requirements`, onUpdate ?? (async ({ request }) => HttpResponse.json({ ...PREREQUISITE, ...(await request.json()) }))),
  );
}

function mount() {
  return renderWithProviders(
    <PanelCorrelativas open onClose={() => {}} programId="9" programSubjectId={135} subjectName="Fisiología" />,
  );
}

describe('PanelCorrelativas requirements by moment', () => {
  it('saves the three requirements of a prerequisite and lists the change before saving', async () => {
    let body = null;
    mockPanel({
      onUpdate: async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ ...PREREQUISITE, ...body });
      },
    });
    const user = userEvent.setup();
    mount();

    await user.selectOptions(await screen.findByLabelText('Para cursar'), 'PASSED_COURSEWORK');

    expect(screen.getByText('1 correlativa por guardar')).toBeInTheDocument();
    const row = screen.getByRole('group', { name: 'Anatomía · para cursar' });
    expect(within(row).getByText('Aprobada')).toBeInTheDocument();
    expect(within(row).getByText('Regularizada')).toBeInTheDocument();
    expect(within(row).getByText('Exige menos')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() =>
      expect(body).toEqual({
        requirementType: 'PASSED_COURSEWORK',
        examRequirementType: 'APPROVED',
        promotionRequirementType: 'APPROVED',
      }),
    );
    expect(await screen.findByText('Guardado')).toBeInTheDocument();
  });

  it('sends NOT_REQUIRED when a moment is set to not require the subject', async () => {
    let body = null;
    mockPanel({
      onUpdate: async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ ...PREREQUISITE, ...body });
      },
    });
    const user = userEvent.setup();
    mount();

    await user.selectOptions(await screen.findByLabelText('Para rendir el final'), 'NOT_REQUIRED');
    expect(screen.getByRole('group', { name: 'Anatomía · para rendir' })).toHaveTextContent('No exige');
    await user.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() => expect(body.examRequirementType).toBe('NOT_REQUIRED'));
  });

  it('blocks saving in the client when promotion would require less than coursing', async () => {
    let calls = 0;
    mockPanel({
      onUpdate: () => {
        calls += 1;
        return HttpResponse.json(PREREQUISITE);
      },
    });
    const user = userEvent.setup();
    mount();

    await user.selectOptions(await screen.findByLabelText('Para promocionar'), 'NOT_REQUIRED');

    expect(screen.getByText('Para promocionar no puede exigir menos que para cursar.')).toBeInTheDocument();
    expect(screen.getByLabelText('Para promocionar')).toBeInvalid();
    const save = screen.getByRole('button', { name: 'Guardar' });
    expect(save).toBeDisabled();
    await user.click(save);
    expect(calls).toBe(0);
  });

  it('explains the backend rejection and keeps the draft when the save fails with 400', async () => {
    mockPanel({ onUpdate: () => HttpResponse.json(errorBody('INVALID_PREREQUISITE'), { status: 400 }) });
    const user = userEvent.setup();
    mount();

    await user.selectOptions(await screen.findByLabelText('Para cursar'), 'PASSED_COURSEWORK');
    await user.click(screen.getByRole('button', { name: 'Guardar' }));

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('No pudimos guardar Anatomía');
    expect(alert).toHaveTextContent('Para promocionar no puede exigir menos que para cursar.');
    expect(screen.getByLabelText('Para cursar')).toHaveValue('PASSED_COURSEWORK');
    expect(screen.queryByText('Guardado')).not.toBeInTheDocument();
  });

  it('discards the pending changes', async () => {
    mockPanel();
    const user = userEvent.setup();
    mount();

    await user.selectOptions(await screen.findByLabelText('Para cursar'), 'PASSED_COURSEWORK');
    await user.click(screen.getByRole('button', { name: 'Descartar' }));

    expect(screen.getByLabelText('Para cursar')).toHaveValue('APPROVED');
    expect(screen.getByText('Sin cambios por aplicar')).toBeInTheDocument();
  });

  it('shows the requirements read-only without the save bar when the user lacks the permission', async () => {
    mockPanel({ permissionCodes: [] });
    mount();

    expect(await screen.findByLabelText('Para cursar')).toBeDisabled();
    expect(screen.getByLabelText('Para rendir el final')).toBeDisabled();
    expect(screen.getByLabelText('Para promocionar')).toBeDisabled();
    expect(screen.queryByRole('button', { name: 'Guardar' })).not.toBeInTheDocument();
  });

  it('shows an updated entry in the history with the requirements of each moment', async () => {
    mockPanel({
      history: prerequisiteHistoryPage([
        prerequisiteHistoryEntry({
          action: 'UPDATED',
          requirementType: 'PASSED_COURSEWORK',
          examRequirementType: 'NOT_REQUIRED',
          promotionRequirementType: 'APPROVED',
        }),
      ]),
    });
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Historial (1)' }));

    const entry = (await screen.findByText(/Cambio/)).closest('li');
    expect(entry).toHaveTextContent('cursar: Regularizada · rendir: No exige · promocionar: Aprobada');
  });

  it('creates several prerequisites at once with a requirement for each moment', async () => {
    let body = null;
    mockPanel({ prerequisites: [] });
    server.use(
      http.post(`${API}/program-subjects/135/prerequisites/bulk`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(bulkPrerequisiteResult());
      }),
    );
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Agregar varias' }));
    await user.click(await screen.findByRole('checkbox', { name: /Bioquímica/ }));
    await user.selectOptions(screen.getByLabelText('Para cursar'), 'PASSED_COURSEWORK');
    await user.selectOptions(screen.getByLabelText('Para rendir el final'), 'NOT_REQUIRED');
    await user.click(screen.getByRole('button', { name: 'Crear 1 correlativa' }));

    await waitFor(() =>
      expect(body).toEqual({
        prerequisiteProgramSubjectIds: [136],
        requirementType: 'PASSED_COURSEWORK',
        examRequirementType: 'NOT_REQUIRED',
        promotionRequirementType: 'APPROVED',
      }),
    );
  });

  it('blocks the bulk creation while promotion requires less than coursing', async () => {
    mockPanel({ prerequisites: [] });
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Agregar varias' }));
    await user.click(await screen.findByRole('checkbox', { name: /Bioquímica/ }));
    await user.selectOptions(screen.getByLabelText('Para promocionar'), 'PASSED_COURSEWORK');
    await user.selectOptions(screen.getByLabelText('Para cursar'), 'APPROVED');

    expect(screen.getByText('Para promocionar no puede exigir menos que para cursar.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Crear 1 correlativa' })).toBeDisabled();
  });

  it('adds one prerequisite with the three requirements', async () => {
    let body = null;
    mockPanel({ prerequisites: [] });
    server.use(
      http.post(`${API}/program-subjects/135/prerequisites`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ id: 1 }, { status: 201 });
      }),
    );
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Agregar una' }));
    await user.click(await screen.findByRole('button', { name: /Anatomía/ }));
    await user.selectOptions(screen.getByLabelText('Para promocionar'), 'APPROVED');
    await user.selectOptions(screen.getByLabelText('Para cursar'), 'PASSED_COURSEWORK');
    await user.selectOptions(screen.getByLabelText('Para rendir el final'), 'PASSED_COURSEWORK');
    await user.click(screen.getByRole('button', { name: 'Agregar' }));

    await waitFor(() =>
      expect(body).toEqual({
        prerequisiteProgramSubjectId: 134,
        requirementType: 'PASSED_COURSEWORK',
        examRequirementType: 'PASSED_COURSEWORK',
        promotionRequirementType: 'APPROVED',
      }),
    );
  });
});
