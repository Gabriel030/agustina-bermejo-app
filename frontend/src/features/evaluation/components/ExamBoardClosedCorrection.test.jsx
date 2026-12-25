import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { examBoardGradeChangeFixture } from '@/test/mocks/examBoardTribunalHandlers';
import { ExamBoardGradesSection } from './ExamBoardGradesSection';

const toastMock = vi.hoisted(() => ({ error: vi.fn(), success: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: toastMock }));

const API = 'http://localhost:8080';

globalThis.ResizeObserver ??= class {
  observe() {}
  unobserve() {}
  disconnect() {}
};

const closedBoard = { id: 6, status: 'CLOSED', examDate: '2026-11-03T18:00:00' };

function registration(id, extra = {}) {
  return {
    id,
    studentName: `Alumno ${id}`,
    dni: `${id}0000`,
    attemptNumber: 1,
    status: 'GRADED',
    finalScore: 3,
    enrollmentId: 100 + id,
    enrollmentKind: 'PROGRAM',
    priorCondition: 'REGULAR',
    finalExamEligibility: { eligible: true, reason: null },
    minApprovalGrade: 6,
    gradeItemId: 9,
    result: 'FAILED',
    writtenScore: null,
    oralScore: null,
    pendingFinalScore: null,
    pendingFinalChangeId: null,
    ...extra,
  };
}

function renderClosed({ role = 'docente', rows = [registration(1)] } = {}) {
  return renderWithProviders(
    <ExamBoardGradesSection mesa={closedBoard} rows={rows} role={role} canWithdraw={false} onWithdraw={vi.fn()} withdrawing={false} />,
  );
}

async function enabledCorrectButton() {
  await waitFor(() => expect(screen.getByRole('button', { name: 'Corregir la nota de Alumno 1' })).toBeEnabled());
  return screen.getByRole('button', { name: 'Corregir la nota de Alumno 1' });
}

async function fillAndConfirm(user, { score, reason }) {
  await user.click(await enabledCorrectButton());
  const sheet = await screen.findByRole('dialog', { name: 'Corregir nota del final' });
  await user.type(within(sheet).getByLabelText('Nota nueva'), score);
  await user.type(within(sheet).getByLabelText('Motivo'), reason);
  await user.click(within(sheet).getByRole('button', { name: 'Revisar cambios' }));
  await user.click(within(sheet).getByRole('button', { name: 'Confirmar corrección' }));
  return sheet;
}

describe('closed board final correction', () => {
  it('given a closed board and the permission, when the tribunal corrects, then it posts the final correction and confirms the applied change', async () => {
    let body;
    server.use(
      http.post(`${API}/exam-boards/6/registrations/1/final-correction`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(examBoardGradeChangeFixture({ registrationId: 1, newScore: 4, reason: body.reason }));
      }),
    );
    const user = userEvent.setup();
    renderClosed();

    await fillAndConfirm(user, { score: '4', reason: 'Error de carga' });

    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Se corrigió la nota de Alumno 1. El cambio quedó en el historial.'));
    expect(body).toEqual({ newScore: 4, reason: 'Error de carga' });
    expect(screen.queryByRole('dialog', { name: 'Corregir nota del final' })).not.toBeInTheDocument();
  });

  it('given a circuit that needs authorization, when the correction is sent, then it says the grade stays pending', async () => {
    server.use(
      http.post(`${API}/exam-boards/6/registrations/1/final-correction`, () =>
        HttpResponse.json(examBoardGradeChangeFixture({ registrationId: 1, newScore: 4, status: 'PENDING_AUTHORIZATION' })),
      ),
    );
    const user = userEvent.setup();
    renderClosed();

    await fillAndConfirm(user, { score: '4', reason: 'Error de carga' });

    await waitFor(() =>
      expect(toastMock.success).toHaveBeenCalledWith('La corrección de Alumno 1 quedó pendiente de autorizar. La nota publicada no cambia hasta entonces.'),
    );
  });

  it('given the sheet is open, then the Ausente toggle is not offered and the student history is listed', async () => {
    server.use(
      http.get(`${API}/exam-boards/6/grade-changes`, () =>
        HttpResponse.json([
          examBoardGradeChangeFixture({ id: 1, registrationId: 1, previousScore: 2, newScore: 3 }),
          examBoardGradeChangeFixture({ id: 2, registrationId: 1, previousScore: 3, newScore: 4 }),
          examBoardGradeChangeFixture({ id: 3, registrationId: 2, previousScore: 5, newScore: 6 }),
        ]),
      ),
    );
    const user = userEvent.setup();
    renderClosed();

    await user.click(await enabledCorrectButton());
    const sheet = await screen.findByRole('dialog', { name: 'Corregir nota del final' });
    expect(await within(sheet).findByText('Final de 2 a 3')).toBeInTheDocument();
    expect(within(sheet).getByText('Final de 3 a 4')).toBeInTheDocument();
    expect(within(sheet).queryByText('Final de 5 a 6')).not.toBeInTheDocument();
    expect(within(sheet).queryByRole('button', { name: /Marcar Ausente/ })).not.toBeInTheDocument();
  });

  it('given the user lacks the permission, then Corregir is disabled', async () => {
    server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['evaluation.read_exam_boards'] })));
    renderClosed();

    const button = await screen.findByRole('button', { name: 'Corregir la nota de Alumno 1' });
    await waitFor(() => expect(screen.getByRole('button', { name: 'Corregir la nota de Alumno 1' })).toBeDisabled());
    expect(button).toBeDisabled();
  });

  it('given a pending final, then it shows the pending grade without Corregir and warns', async () => {
    renderClosed({ rows: [registration(1, { finalScore: null, status: 'REGISTERED', result: null, pendingFinalScore: 7, pendingFinalChangeId: 40 })] });

    expect(await screen.findAllByText('Pendiente de autorizar')).not.toHaveLength(0);
    expect(screen.getByText('7')).toBeInTheDocument();
    expect(screen.getByText('Hay notas pendientes de autorizar')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Corregir la nota de Alumno 1' })).not.toBeInTheDocument();
  });

  it('given the backend refuses the correction, then the sheet stays open with the message', async () => {
    server.use(
      http.post(`${API}/exam-boards/6/registrations/1/final-correction`, () =>
        HttpResponse.json(errorBody('NOT_EXAM_BOARD_TRIBUNAL_MEMBER'), { status: 404 }),
      ),
    );
    const user = userEvent.setup();
    renderClosed();

    const sheet = await fillAndConfirm(user, { score: '4', reason: 'Error de carga' });

    expect(await within(sheet).findByRole('alert')).toBeInTheDocument();
    expect(screen.getByRole('dialog', { name: 'Corregir nota del final' })).toBeInTheDocument();
  });

  it('given a role outside the tribunal, then it does not offer the correction', () => {
    renderClosed({ role: 'preceptor' });

    expect(screen.queryByRole('button', { name: 'Corregir la nota de Alumno 1' })).not.toBeInTheDocument();
    expect(screen.getByText('Las notas están firmes. Las correcciones las envía el tribunal de la mesa.')).toBeInTheDocument();
  });
});
