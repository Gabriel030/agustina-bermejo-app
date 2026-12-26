import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { subjectFixture } from '@/test/fixtures/subjects';
import { syllabusVersionFixture, syllabusViewFixture, syllabusVersionSummaryFixture } from '@/test/fixtures/syllabus';
import { SubjectSyllabusPage } from '@/features/academic-structure/pages/SubjectSyllabusPage';

const toastMock = vi.hoisted(() => ({ success: vi.fn(), warning: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', () => ({ toast: toastMock }));

const API = 'http://localhost:8080';
const ROUTE = '/administrativo/gestion-academica/7/programa';

function mountSubjectProgram() {
  return renderWithProviders(
    <Routes>
      <Route path="/administrativo/gestion-academica/:id/programa" element={<SubjectSyllabusPage />} />
    </Routes>,
    { route: ROUTE },
  );
}

function mockSubjectAndPermissions() {
  server.use(
    http.get(`${API}/subjects/7`, () => HttpResponse.json(subjectFixture({ id: 7, name: 'Anatomía' }))),
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['academicstructure.manage_subjects'] })),
  );
}

const sourceProgram = syllabusVersionFixture({ number: 3, introduction: 'Programa de origen' });

describe('SubjectSyllabusPage association', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('given a subject without program, when the user associates another subject program, then the source id is sent after the confirmation step', async () => {
    const user = userEvent.setup();
    let associatedSourceId = null;
    mockSubjectAndPermissions();
    server.use(
      http.get(`${API}/subjects`, () =>
        HttpResponse.json([
          subjectFixture({ id: 7, name: 'Anatomía' }),
          subjectFixture({ id: 9, name: 'Fisiología', programNames: ['Enfermería'], syllabus: sourceProgram }),
          subjectFixture({ id: 10, name: 'Química', syllabus: null }),
        ]),
      ),
      http.get(`${API}/subjects/7/syllabus`, () => HttpResponse.json(syllabusViewFixture())),
      http.put(`${API}/subjects/7/syllabus/association`, async ({ request }) => {
        associatedSourceId = (await request.json()).sourceId;
        return HttpResponse.json(syllabusViewFixture({ relation: 'ASSOCIATED', origin: { id: 9, kind: 'SUBJECT', name: 'Fisiología' } }));
      }),
    );
    mountSubjectProgram();

    await user.click(await screen.findByRole('button', { name: 'Usar el programa de otra materia o versión' }));
    expect(await screen.findByRole('radio', { name: /Fisiología/ })).toBeInTheDocument();
    expect(screen.queryByRole('radio', { name: /Química/ })).not.toBeInTheDocument();

    await user.click(screen.getByRole('radio', { name: /Fisiología/ }));
    await user.click(screen.getByRole('button', { name: 'Usar este programa' }));
    const dialog = await screen.findByRole('alertdialog');
    expect(within(dialog).getByText('Solo lectura: lo edita la materia de origen')).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Usar este programa' }));

    await waitFor(() => expect(associatedSourceId).toBe(9));
    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Ahora usa el programa de «Fisiología»'));
  });

  it('given an associated program, when the user stops associating and copies the current version, then copyCurrent is sent', async () => {
    const user = userEvent.setup();
    let copyCurrentParam = null;
    mockSubjectAndPermissions();
    server.use(
      http.get(`${API}/subjects/7/syllabus`, () =>
        HttpResponse.json(
          syllabusViewFixture({
            relation: 'ASSOCIATED',
            origin: { id: 9, kind: 'SUBJECT', name: 'Fisiología' },
            current: sourceProgram,
            versions: [syllabusVersionSummaryFixture(sourceProgram)],
            syllabusId: 33,
          }),
        ),
      ),
      http.delete(`${API}/subjects/7/syllabus/association`, ({ request }) => {
        copyCurrentParam = new URL(request.url).searchParams.get('copyCurrent');
        return HttpResponse.json(syllabusViewFixture({ relation: 'OWN', syllabusId: 34 }));
      }),
    );
    mountSubjectProgram();

    await user.click(await screen.findByRole('button', { name: 'Dejar de usar este programa' }));
    const dialog = await screen.findByRole('dialog');
    await user.click(within(dialog).getByRole('radio', { name: /Copiar la versión vigente/ }));
    await user.click(within(dialog).getByRole('button', { name: 'Siguiente' }));
    await user.click(within(dialog).getByRole('button', { name: 'Dejar de usar este programa' }));

    await waitFor(() => expect(copyCurrentParam).toBe('true'));
    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Ahora este programa es propio'));
  });
});
