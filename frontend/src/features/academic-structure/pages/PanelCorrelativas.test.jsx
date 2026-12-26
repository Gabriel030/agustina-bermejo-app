import { describe, expect, it } from 'vitest';
import { errorBody } from '@/test/fixtures/errors';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PanelCorrelativas } from './PanelCorrelativas';
import {
  bulkPrerequisiteResult,
  prerequisiteHistoryEntry,
  prerequisiteHistoryPage,
  prerequisiteRemovalPreview,
} from '@/test/mocks/prerequisiteAuditHandlers';

const API = 'http://localhost:8080';

const PLAN = [
  { id: 134, subjectCode: 'S001', subjectName: 'Anatomía', curricularYear: 1, status: 'ACTIVE' },
  { id: 135, subjectCode: 'S003', subjectName: 'Fisiología', curricularYear: 2, status: 'ACTIVE' },
  { id: 136, subjectCode: 'S004', subjectName: 'Bioquímica', curricularYear: 1, status: 'ACTIVE' },
];

const MANAGE = ['academicstructure.manage_programs'];

const EXISTING_PREREQUISITE = {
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

function mockPanel({ onPrerequisite, onCorequisite, permissionCodes = MANAGE, prerequisites = [], history, onHistory } = {}) {
  server.use(
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })),
    http.get(
      `${API}/program-subjects/135/prerequisite-history`,
      onHistory ?? (() => HttpResponse.json(history ?? prerequisiteHistoryPage([]))),
    ),
    http.get(`${API}/programs/9/subjects`, () => HttpResponse.json(PLAN)),
    http.get(`${API}/program-subjects/135/prerequisites`, () => HttpResponse.json(prerequisites)),
    http.get(`${API}/program-subjects/135/corequisites`, () => HttpResponse.json([])),
    http.post(`${API}/program-subjects/135/prerequisites`, onPrerequisite ?? (() => HttpResponse.json({ id: 1 }, { status: 201 }))),
    http.post(`${API}/program-subjects/135/corequisites`, onCorequisite ??
      (() =>
        HttpResponse.json(
          { id: 1, corequisiteProgramSubjectId: 136, corequisiteSubjectCode: 'BIO-2', corequisiteSubjectName: 'Biología' },
          { status: 201 },
        ))),
  );
}

function mount() {
  return renderWithProviders(
    <PanelCorrelativas open onClose={() => {}} programId="9" programSubjectId={135} subjectName="Fisiología" />,
  );
}

describe('PanelCorrelativas', () => {
  it('picks the prerequisite from the other subjects of the plan instead of typing an internal id', async () => {
    let body = null;
    mockPanel({
      onPrerequisite: async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ id: 1 }, { status: 201 });
      },
    });
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Agregar una' }));
    expect(screen.queryByPlaceholderText(/ID de la relación/)).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Fisiología/ })).not.toBeInTheDocument();

    await user.type(screen.getByPlaceholderText('Buscar materia del plan…'), 'anat');
    expect(screen.queryByRole('button', { name: /Bioquímica/ })).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Anatomía/ }));
    await user.click(screen.getByRole('button', { name: 'Agregar' }));

    await waitFor(() => expect(body).toEqual({
        prerequisiteProgramSubjectId: 134,
        requirementType: 'APPROVED',
        examRequirementType: 'APPROVED',
        promotionRequirementType: 'APPROVED',
      }),
    );
  });

  it('explains why the backend rejected the prerequisite', async () => {
    mockPanel({ onPrerequisite: () => HttpResponse.json(errorBody('CIRCULAR_PREREQUISITE'), { status: 400 }) });
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Agregar una' }));
    await user.click(await screen.findByRole('button', { name: /Anatomía/ }));
    await user.click(screen.getByRole('button', { name: 'Agregar' }));

    expect(await screen.findByText('Esa correlativa armaría un ciclo con otra que ya existe.')).toBeInTheDocument();
  });

  it('picks the corequisite from the plan too', async () => {
    let body = null;
    mockPanel({
      onCorequisite: async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(
          { id: 1, corequisiteProgramSubjectId: 136, corequisiteSubjectCode: 'BIO-2', corequisiteSubjectName: 'Biología' },
          { status: 201 },
        );
      },
    });
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Agregar co-requisito' }));
    await user.click(await screen.findByRole('button', { name: /Bioquímica/ }));
    await user.click(screen.getByRole('button', { name: 'Agregar' }));

    await waitFor(() => expect(body).toEqual({ corequisiteProgramSubjectId: 136 }));
  });

  it('keeps the prerequisite when the removal confirmation is cancelled', async () => {
    let deleted = false;
    mockPanel({ prerequisites: [EXISTING_PREREQUISITE] });
    server.use(
      http.get(`${API}/program-subjects/prerequisites/900/removal-preview`, () => HttpResponse.json(prerequisiteRemovalPreview())),
      http.delete(`${API}/program-subjects/prerequisites/900`, () => {
        deleted = true;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Quitar correlativa Anatomía' }));
    expect(await screen.findByText('¿Quitar la correlativa?')).toBeInTheDocument();
    expect(screen.getByText('Fisiología ya no va a exigir Anatomía (Aprobada · nota mínima 4).')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Cancelar' }));

    await waitFor(() => expect(screen.queryByText('¿Quitar la correlativa?')).not.toBeInTheDocument());
    expect(deleted).toBe(false);
  });

  it('deletes the prerequisite once the removal is confirmed', async () => {
    let deleted = false;
    mockPanel({ prerequisites: [EXISTING_PREREQUISITE] });
    server.use(
      http.get(`${API}/program-subjects/prerequisites/900/removal-preview`, () => HttpResponse.json(prerequisiteRemovalPreview())),
      http.delete(`${API}/program-subjects/prerequisites/900`, () => {
        deleted = true;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Quitar correlativa Anatomía' }));
    const confirm = await screen.findByRole('button', { name: 'Quitar correlativa' });
    await waitFor(() => expect(confirm).toBeEnabled());
    await user.click(confirm);

    await waitFor(() => expect(deleted).toBe(true));
  });

  it('warns which other plans map the subject before removing it', async () => {
    mockPanel({ prerequisites: [EXISTING_PREREQUISITE] });
    server.use(
      http.get(`${API}/program-subjects/prerequisites/900/removal-preview`, () =>
        HttpResponse.json(
          prerequisiteRemovalPreview({ affectedPlans: [{ planId: 11, planName: 'Plan 2019', versionNumber: 1, mappingId: 5 }] }),
        ),
      ),
    );
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Quitar correlativa Anatomía' }));

    expect(await screen.findByText('Otros planes la usan por mapeo')).toBeInTheDocument();
    expect(screen.getByText(/Plan 2019/)).toBeInTheDocument();
  });

  it('tells the user nothing changed when the removal fails', async () => {
    mockPanel({ prerequisites: [EXISTING_PREREQUISITE] });
    server.use(
      http.get(`${API}/program-subjects/prerequisites/900/removal-preview`, () => HttpResponse.json(prerequisiteRemovalPreview())),
      http.delete(`${API}/program-subjects/prerequisites/900`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })),
    );
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Quitar correlativa Anatomía' }));
    const confirm = await screen.findByRole('button', { name: 'Quitar correlativa' });
    await waitFor(() => expect(confirm).toBeEnabled());
    await user.click(confirm);

    expect(await screen.findByText('No pudimos quitar la correlativa')).toBeInTheDocument();
  });

  it('shows who loaded each prerequisite and when, from the history', async () => {
    mockPanel({
      prerequisites: [EXISTING_PREREQUISITE],
      history: prerequisiteHistoryPage([prerequisiteHistoryEntry({ prerequisiteProgramSubjectId: 134 })]),
    });
    mount();

    expect(await screen.findByText('Cargada por Laura Gómez el 20/12/2026')).toBeInTheDocument();
  });

  it('lists the history entries when the history is opened', async () => {
    mockPanel({
      history: prerequisiteHistoryPage([
        prerequisiteHistoryEntry({ id: 1, action: 'CREATED' }),
        prerequisiteHistoryEntry({ id: 2, action: 'REMOVED', actorName: 'Pedro Díaz', occurredAt: '2026-12-21T09:00:00' }),
      ]),
    });
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Historial (2)' }));

    expect(await screen.findByText(/21\/12\/2026/)).toHaveTextContent('Baja · Anatomía · Pedro Díaz');
  });

  it('offers a retry when the history cannot be loaded', async () => {
    mockPanel({ onHistory: () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 }) });
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Historial' }));

    expect(await screen.findByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('hides every change action and explains why when the user lacks the permission', async () => {
    mockPanel({ permissionCodes: [], prerequisites: [EXISTING_PREREQUISITE] });
    mount();

    expect(await screen.findByText('Para cambiar correlativas hace falta el permiso de Gestión académica.')).toBeInTheDocument();
    await screen.findByText('Anatomía');
    expect(screen.queryByRole('button', { name: 'Agregar varias' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Quitar correlativa Anatomía' })).not.toBeInTheDocument();
  });

  it('creates several prerequisites at once and reports the skipped ones', async () => {
    let body = null;
    mockPanel({ prerequisites: [EXISTING_PREREQUISITE] });
    server.use(
      http.post(`${API}/program-subjects/135/prerequisites/bulk`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(bulkPrerequisiteResult({ skipped: [{ prerequisiteProgramSubjectId: 134, prerequisiteSubjectName: 'Anatomía' }] }));
      }),
    );
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Agregar varias' }));
    expect(await screen.findByText('ya es correlativa, se omite')).toBeInTheDocument();
    await user.click(await screen.findByRole('checkbox', { name: /Bioquímica/ }));
    expect(screen.getByText('Se van a crear 1')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Crear 1 correlativa' }));

    await waitFor(() => expect(body).toEqual({
        prerequisiteProgramSubjectIds: [136],
        requirementType: 'APPROVED',
        examRequirementType: 'APPROVED',
        promotionRequirementType: 'APPROVED',
      }),
    );
    expect(await screen.findByText('Se creó 1 correlativa')).toBeInTheDocument();
    expect(screen.getByText('Se omitió 1 que ya existía.')).toBeInTheDocument();
  });

  it('blocks the bulk creation while a selected subject forms a cycle', async () => {
    mockPanel();
    server.use(
      http.post(`${API}/program-subjects/135/prerequisites/bulk`, () =>
        HttpResponse.json(
          bulkPrerequisiteResult({
            created: [],
            rejected: [{ prerequisiteProgramSubjectId: 136, prerequisiteSubjectName: 'Bioquímica', reason: 'CYCLE' }],
          }),
        ),
      ),
    );
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: 'Agregar varias' }));
    await user.click(await screen.findByRole('checkbox', { name: /Bioquímica/ }));
    await user.click(screen.getByRole('button', { name: 'Crear 1 correlativa' }));

    expect(await screen.findByText('Forma un ciclo')).toBeInTheDocument();
    expect(screen.getByText('Sacá la materia que forma un ciclo')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Crear 1 correlativa' })).toBeDisabled();

    await user.click(screen.getByRole('checkbox', { name: /Bioquímica/ }));
    expect(screen.queryByText('Forma un ciclo')).not.toBeInTheDocument();
  });
});
