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

  it('given an own program with a draft, when it opens, then the draft content is shown and can be published', async () => {
    mockSubjectAndPermissions();
    mockStatefulProgram(ownProgramView());
    mountSubjectProgram();

    expect(await screen.findByLabelText('Síntesis')).toHaveValue('Síntesis en borrador');
    expect(screen.getByRole('button', { name: 'Publicar' })).toBeEnabled();
    expect(screen.getByText('Vigente: versión 1')).toBeInTheDocument();
    expect(screen.getByText('Borrador en curso')).toBeInTheDocument();
  });

  it('given a published program without draft, when the user creates a draft, then the form becomes editable', async () => {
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

    expect(await screen.findByLabelText('Síntesis')).toBeDisabled();
    await user.click(screen.getByRole('button', { name: 'Crear borrador' }));

    await waitFor(() => expect(screen.getByLabelText('Síntesis')).toBeEnabled());
    expect(screen.getByRole('button', { name: 'Guardar borrador' })).toBeInTheDocument();
  });

  it('given an unsaved edit, when the user looks at publishing, then publishing waits until the draft is saved', async () => {
    const user = userEvent.setup();
    mockSubjectAndPermissions();
    mockStatefulProgram(ownProgramView());
    mountSubjectProgram();

    const introduction = await screen.findByLabelText('Síntesis');
    await user.type(introduction, ' revisada');
    expect(screen.getByRole('button', { name: 'Publicar' })).toBeDisabled();

    await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));

    await waitFor(() => expect(screen.getByRole('button', { name: 'Publicar' })).toBeEnabled());
    expect(toastMock.success).toHaveBeenCalledWith('Borrador guardado');
  });

  it('given a unit without title, when the draft is open, then publishing is blocked with the reason', async () => {
    mockSubjectAndPermissions();
    mockStatefulProgram(
      ownProgramView({ draft: syllabusVersionFixture({ id: 102, number: 2, status: 'DRAFT', publishedAt: null, units: [{ title: '', content: '', topics: [] }] }) }),
    );
    mountSubjectProgram();

    expect(await screen.findByRole('button', { name: 'Publicar' })).toBeDisabled();
    expect(screen.getByText('Falta el título de una unidad.')).toBeInTheDocument();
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

    await user.click(await screen.findByRole('button', { name: 'Publicar' }));
    const dialog = await screen.findByRole('alertdialog');
    expect(within(dialog).getByText(/Lo comparten 2 materias/)).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Publicar' }));

    await waitFor(() => expect(publishRequests).toBe(1));
    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Versión 2 publicada'));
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

    await user.click(await screen.findByRole('button', { name: 'Publicar' }));
    const dialog = await screen.findByRole('alertdialog');
    await user.click(within(dialog).getByRole('button', { name: 'Publicar' }));

    await waitFor(() => expect(toastMock.error).toHaveBeenCalledWith('Hay unidades sin título: completalo antes de publicar.'));
    expect(screen.getByRole('alertdialog')).toBeInTheDocument();
  });

  it('given a program associated to another subject, when it opens, then it is read-only and points to the origin', async () => {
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

    expect(await screen.findByText(/Lo edita «Anatomía general»/)).toBeInTheDocument();
    expect(screen.getByLabelText('Síntesis')).toBeDisabled();
    expect(screen.queryByRole('button', { name: 'Guardar borrador' })).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Dejar de asociar' })).toBeInTheDocument();
  });

  it('given a user who cannot manage subjects, when the program opens, then it shows the read-only notice and no publishing actions', async () => {
    mockSubjectAndPermissions([]);
    mockStatefulProgram(ownProgramView());
    mountSubjectProgram();

    expect(await screen.findByText('Tu rol puede ver el programa pero no cambiarlo.')).toBeInTheDocument();
    expect(screen.getByLabelText('Síntesis')).toBeDisabled();
    expect(screen.queryByRole('button', { name: 'Publicar' })).not.toBeInTheDocument();
  });
});
