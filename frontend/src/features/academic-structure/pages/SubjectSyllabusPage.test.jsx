import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { subjectFixture } from '@/test/fixtures/subjects';
import { syllabusVersionFixture, syllabusViewFixture, syllabusVersionSummaryFixture } from '@/test/fixtures/syllabus';
import { SubjectSyllabusPage } from './SubjectSyllabusPage';

const toastMock = vi.hoisted(() => ({ success: vi.fn(), warning: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', () => ({ toast: toastMock }));

const API = 'http://localhost:8080';
const MANAGE_SUBJECTS = 'academicstructure.manage_subjects';

const publishedVersion = syllabusVersionFixture({ number: 1, introduction: 'Síntesis publicada' });
const draftVersion = syllabusVersionFixture({ id: 102, number: 2, status: 'DRAFT', publishedAt: null, introduction: 'Síntesis en borrador' });

function ownProgramView(overrides = {}) {
  return syllabusViewFixture({
    relation: 'OWN',
    syllabusId: 33,
    current: publishedVersion,
    draft: draftVersion,
    versions: [syllabusVersionSummaryFixture(publishedVersion), syllabusVersionSummaryFixture(draftVersion)],
    ...overrides,
  });
}

function mockSubjectAndPermissions(permissionCodes = [MANAGE_SUBJECTS]) {
  server.use(
    http.get(`${API}/subjects/7`, () => HttpResponse.json(subjectFixture({ id: 7, name: 'Anatomía' }))),
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })),
  );
}

function mockStatefulProgram(initialView) {
  let view = initialView;
  server.use(
    http.get(`${API}/subjects/7/syllabus`, () => HttpResponse.json(view)),
    http.put(`${API}/subjects/7/syllabus/draft`, async ({ request }) => {
      const body = await request.json();
      const draft = syllabusVersionFixture({ ...body, id: 102, number: 2, status: 'DRAFT', publishedAt: null });
      view = { ...view, draft };
      return HttpResponse.json(draft);
    }),
  );
}

function mountSubjectProgram() {
  return renderWithProviders(
    <Routes>
      <Route path="/administrativo/gestion-academica/:id/programa" element={<SubjectSyllabusPage />} />
    </Routes>,
    { route: '/administrativo/gestion-academica/7/programa' },
  );
}

describe('SubjectSyllabusPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('given an own program with a draft, when it opens, then the draft is editable and the publish action names its version', async () => {
    mockSubjectAndPermissions();
    mockStatefulProgram(ownProgramView());
    mountSubjectProgram();

    expect(await screen.findByRole('textbox', { name: 'Síntesis introductoria' })).toHaveValue('Síntesis en borrador');
    expect(screen.getByText('Borrador · versión 2')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Publicar versión 2' })).toBeEnabled();
  });

  it('given a published program, when the user edits it, then a draft is created from the current version and the form becomes editable', async () => {
    const user = userEvent.setup();
    mockSubjectAndPermissions();
    let view = ownProgramView({ draft: null, versions: [syllabusVersionSummaryFixture(publishedVersion)] });
    server.use(
      http.get(`${API}/subjects/7/syllabus`, () => HttpResponse.json(view)),
      http.post(`${API}/subjects/7/syllabus/draft-from-current`, () => {
        view = ownProgramView({ versions: [syllabusVersionSummaryFixture(publishedVersion)] });
        return HttpResponse.json(draftVersion);
      }),
    );
    mountSubjectProgram();

    expect(await screen.findByText('Síntesis publicada')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Editar programa' }));

    expect(await screen.findByRole('textbox', { name: 'Síntesis introductoria' })).toBeEnabled();
    expect(screen.getByRole('button', { name: 'Guardar borrador' })).toBeInTheDocument();
  });

  it('given an unsaved edit, when the user saves the draft, then the confirmation is shown and the status reflects the save', async () => {
    const user = userEvent.setup();
    mockSubjectAndPermissions();
    mockStatefulProgram(ownProgramView());
    mountSubjectProgram();

    const introduction = await screen.findByRole('textbox', { name: 'Síntesis introductoria' });
    await user.type(introduction, ' revisada');
    expect(screen.getByText('Hay cambios sin guardar')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));

    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Borrador guardado.'));
    expect(screen.getByText('Borrador guardado, sin cambios pendientes')).toBeInTheDocument();
  });

  it('given a unit without title, when the user publishes, then the form explains the problem and the dialog does not open', async () => {
    const user = userEvent.setup();
    mockSubjectAndPermissions();
    mockStatefulProgram(
      ownProgramView({
        draft: syllabusVersionFixture({ id: 102, number: 2, status: 'DRAFT', publishedAt: null, units: [{ title: '', content: 'Texto', topics: [] }] }),
      }),
    );
    mountSubjectProgram();

    await user.click(await screen.findByRole('button', { name: 'Publicar versión 2' }));

    expect((await screen.findByText('No se puede publicar todavía')).closest('[role=alert]')).toBeInTheDocument();
    expect(screen.getByRole('textbox', { name: 'Título de la unidad' })).toHaveFocus();
    expect(screen.getByRole('textbox', { name: 'Título de la unidad' })).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByText('Poné un título para poder publicar.')).toBeInTheDocument();
    expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
  });

  it('given a draft ready to publish, when the user confirms, then the publish request runs and the version is announced', async () => {
    const user = userEvent.setup();
    let publishRequests = 0;
    mockSubjectAndPermissions();
    mockStatefulProgram(ownProgramView({ sharedByCount: 2 }));
    server.use(
      http.post(`${API}/subjects/7/syllabus/publish`, () => {
        publishRequests += 1;
        return HttpResponse.json(syllabusVersionFixture({ number: 2, introduction: 'Síntesis en borrador' }));
      }),
    );
    mountSubjectProgram();

    await user.click(await screen.findByRole('button', { name: 'Publicar versión 2' }));
    const dialog = await screen.findByRole('alertdialog');
    expect(within(dialog).getByRole('heading', { name: '¿Publicar la versión 2?' })).toBeInTheDocument();
    expect(within(dialog).getByText('Vigente hoy: v1')).toBeInTheDocument();
    expect(within(dialog).getByText(/La van a ver 2 materias apenas publiques/)).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Publicar versión 2' }));

    await waitFor(() => expect(publishRequests).toBe(1));
    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Se publicó la versión 2. Ya la ven 2 materias.'));
  });

  it('given unsaved changes, when the user confirms the publish, then the draft is saved before publishing', async () => {
    const user = userEvent.setup();
    let saveRequests = 0;
    let publishRequests = 0;
    mockSubjectAndPermissions();
    mockStatefulProgram(ownProgramView());
    server.use(
      http.put(`${API}/subjects/7/syllabus/draft`, () => {
        saveRequests += 1;
        return HttpResponse.json(draftVersion);
      }),
      http.post(`${API}/subjects/7/syllabus/publish`, () => {
        publishRequests += 1;
        return HttpResponse.json(syllabusVersionFixture({ number: 2 }));
      }),
    );
    mountSubjectProgram();

    await user.type(await screen.findByRole('textbox', { name: 'Síntesis introductoria' }), ' final');
    await user.click(screen.getByRole('button', { name: 'Publicar versión 2' }));
    const dialog = await screen.findByRole('alertdialog');
    await user.click(within(dialog).getByRole('button', { name: 'Publicar versión 2' }));

    await waitFor(() => expect(publishRequests).toBe(1));
    expect(saveRequests).toBe(1);
  });

  it('given the server refuses the publish, when the user confirms, then the domain message is shown and the dialog stays open', async () => {
    const user = userEvent.setup();
    mockSubjectAndPermissions();
    mockStatefulProgram(ownProgramView());
    server.use(
      http.post(`${API}/subjects/7/syllabus/publish`, () =>
        HttpResponse.json(errorBody('SYLLABUS_UNITS_WITHOUT_TITLE', { details: { unitsWithoutTitle: 1 } }), { status: 409 }),
      ),
    );
    mountSubjectProgram();

    await user.click(await screen.findByRole('button', { name: 'Publicar versión 2' }));
    const dialog = await screen.findByRole('alertdialog');
    await user.click(within(dialog).getByRole('button', { name: 'Publicar versión 2' }));

    await waitFor(() => expect(toastMock.error).toHaveBeenCalledWith('Hay unidades sin título: completalo antes de publicar.'));
    expect(screen.getByRole('alertdialog')).toBeInTheDocument();
  });

  it('given a draft, when the user discards it from the more menu, then the draft request runs and the published version is shown again', async () => {
    const user = userEvent.setup();
    let discardRequests = 0;
    let view = ownProgramView();
    mockSubjectAndPermissions();
    server.use(
      http.get(`${API}/subjects/7/syllabus`, () => HttpResponse.json(view)),
      http.delete(`${API}/subjects/7/syllabus/draft`, () => {
        discardRequests += 1;
        view = ownProgramView({ draft: null, versions: [syllabusVersionSummaryFixture(publishedVersion)] });
        return new HttpResponse(null, { status: 204 });
      }),
    );
    mountSubjectProgram();

    await user.click(await screen.findByRole('button', { name: 'Más acciones' }));
    await user.click(await screen.findByRole('menuitem', { name: 'Descartar borrador' }));
    const dialog = await screen.findByRole('alertdialog');
    expect(within(dialog).getByText(/Se pierden los cambios del borrador de la versión 2/)).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Descartar borrador' }));

    await waitFor(() => expect(discardRequests).toBe(1));
    expect(await screen.findByText('Síntesis publicada')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Guardar borrador' })).not.toBeInTheDocument();
  });

  it('given a program associated to another subject, when it opens, then it is read-only and offers to stop using it', async () => {
    mockSubjectAndPermissions();
    server.use(
      http.get(`${API}/subjects/7/syllabus`, () =>
        HttpResponse.json(
          syllabusViewFixture({
            relation: 'ASSOCIATED',
            origin: { id: 3, kind: 'SUBJECT', name: 'Anatomía general' },
            current: publishedVersion,
            versions: [syllabusVersionSummaryFixture(publishedVersion)],
            syllabusId: 33,
          }),
        ),
      ),
    );
    mountSubjectProgram();

    expect(await screen.findByText('Programa de Anatomía general')).toBeInTheDocument();
    expect(screen.getByText('Asociado')).toBeInTheDocument();
    expect(screen.getByText('Síntesis publicada')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Guardar borrador' })).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Dejar de usar este programa' })).toBeInTheDocument();
  });

  it('given a user who cannot manage subjects, when the program opens, then it shows the read-only notice and no editing actions', async () => {
    mockSubjectAndPermissions([]);
    mockStatefulProgram(ownProgramView({ draft: null, versions: [syllabusVersionSummaryFixture(publishedVersion)] }));
    mountSubjectProgram();

    expect(await screen.findByText('Tu rol puede ver el programa pero no cambiarlo.')).toBeInTheDocument();
    expect(screen.getByText('Síntesis publicada')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Editar programa' })).not.toBeInTheDocument();
  });

  it('given a subject without program, when the user starts loading one, then the blank editor opens with the empty draft', async () => {
    const user = userEvent.setup();
    mockSubjectAndPermissions();
    mockStatefulProgram(syllabusViewFixture({ relation: 'OWN', current: null, draft: null, versions: [], syllabusId: null }));
    mountSubjectProgram();

    expect(await screen.findByText('Esta materia todavía no tiene programa')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Empezar a cargar el programa' }));

    expect(await screen.findByRole('textbox', { name: 'Síntesis introductoria' })).toHaveValue('');
    expect(screen.getByText('Borrador · versión 1')).toBeInTheDocument();
  });

  it('given a first draft with typed text, when the user saves it, then the same field keeps the text', async () => {
    const user = userEvent.setup();
    mockSubjectAndPermissions();
    mockStatefulProgram(syllabusViewFixture({ relation: 'OWN', current: null, draft: null, versions: [], syllabusId: null }));
    mountSubjectProgram();

    await user.click(await screen.findByRole('button', { name: 'Empezar a cargar el programa' }));
    const introduction = await screen.findByRole('textbox', { name: 'Síntesis introductoria' });
    await user.type(introduction, 'Texto recién escrito');
    await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));

    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Borrador guardado.'));
    expect(screen.getByRole('textbox', { name: 'Síntesis introductoria' })).toBe(introduction);
    expect(introduction).toHaveValue('Texto recién escrito');
  });

  it('given unsaved edits, when the user tries to open an older version, then the action is disabled with its reason', async () => {
    const user = userEvent.setup();
    const currentVersion = syllabusVersionFixture({ number: 2, introduction: 'Síntesis vigente' });
    mockSubjectAndPermissions();
    mockStatefulProgram(
      ownProgramView({
        current: currentVersion,
        draft: syllabusVersionFixture({ id: 103, number: 3, status: 'DRAFT', publishedAt: null, introduction: 'Síntesis en borrador' }),
        versions: [syllabusVersionSummaryFixture(publishedVersion), syllabusVersionSummaryFixture(currentVersion)],
      }),
    );
    mountSubjectProgram();

    await user.type(await screen.findByRole('textbox', { name: 'Síntesis introductoria' }), ' cambio');

    expect(screen.getByRole('button', { name: 'Ver Versión 1' })).toBeDisabled();
  });

  it('given an older version, when its request fails, then a load error with retry is shown instead of an empty form', async () => {
    const user = userEvent.setup();
    mockSubjectAndPermissions();
    const currentVersion = syllabusVersionFixture({ number: 2, introduction: 'Síntesis vigente' });
    mockStatefulProgram(
      ownProgramView({
        current: currentVersion,
        draft: null,
        versions: [syllabusVersionSummaryFixture(publishedVersion), syllabusVersionSummaryFixture(currentVersion)],
      }),
    );
    server.use(http.get(`${API}/subjects/7/syllabus/versions/1`, () => HttpResponse.json(errorBody('SYLLABUS_NOT_FOUND'), { status: 503 })));
    mountSubjectProgram();

    await user.click(await screen.findByRole('button', { name: 'Ver Versión 1' }));

    expect(await screen.findByText('No pudimos cargar la versión')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('given a unit with content, when the user removes it, then a confirmation keeps the unit until accepted', async () => {
    const user = userEvent.setup();
    mockSubjectAndPermissions();
    mockStatefulProgram(ownProgramView());
    mountSubjectProgram();

    await user.click(await screen.findByRole('button', { name: 'Quitar unidad 1: Unidad 1' }));
    const dialog = await screen.findByRole('alertdialog');
    expect(within(dialog).getByText('¿Quitar la unidad 1?')).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Cancelar' }));

    expect(screen.getByRole('button', { name: 'Quitar unidad 1: Unidad 1' })).toBeInTheDocument();
  });
});
