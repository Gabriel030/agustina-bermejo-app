import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { examBoardGradeChangeFixture } from '@/test/mocks/examBoardTribunalHandlers';
import { ExamBoardCorrectionsCard } from './ExamBoardCorrectionsCard';

const toastMock = vi.hoisted(() => ({ error: vi.fn(), success: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: toastMock }));

const API = 'http://localhost:8080';

const applied = examBoardGradeChangeFixture({ id: 1, studentName: 'Julián Ortega', previousScore: 3, newScore: 4 });
const pending = examBoardGradeChangeFixture({
  id: 2,
  registrationId: 502,
  studentName: 'Tomás Aguirre',
  previousScore: 6,
  newScore: 7,
  status: 'PENDING_AUTHORIZATION',
  actorName: 'Pablo Ledesma',
});

function serveChanges(items) {
  server.use(http.get(`${API}/exam-boards/6/grade-changes`, () => HttpResponse.json(items)));
}

function renderCard({ closed = true, canAuthorize = true } = {}) {
  return renderWithProviders(<ExamBoardCorrectionsCard boardId="6" closed={closed} canAuthorize={canAuthorize} />);
}

describe('ExamBoardCorrectionsCard', () => {
  it('given the request is in flight, then it shows a placeholder and no list', () => {
    server.use(http.get(`${API}/exam-boards/6/grade-changes`, () => new Promise(() => {})));
    renderCard();

    expect(screen.queryByRole('heading', { name: 'Correcciones' })).not.toBeInTheDocument();
  });

  it('given the request fails, then it offers to retry and loads the list on retry', async () => {
    let failing = true;
    server.use(
      http.get(`${API}/exam-boards/6/grade-changes`, () =>
        failing ? HttpResponse.json(errorBody('INTERNAL_ERROR', { retryable: true }), { status: 500 }) : HttpResponse.json([applied]),
      ),
    );
    const user = userEvent.setup();
    renderCard();

    const retry = await screen.findByRole('button', { name: 'Reintentar' }, { timeout: 8000 });
    failing = false;
    await user.click(retry);

    expect(await screen.findByText('Final de 3 a 4')).toBeInTheDocument();
  });

  it('given a closed board without corrections, then it says so', async () => {
    serveChanges([]);
    renderCard();

    expect(await screen.findByText('Todavía no hay correcciones en esta mesa.')).toBeInTheDocument();
  });

  it('given an open board without corrections, then it renders nothing', async () => {
    serveChanges([]);
    const { container } = renderCard({ closed: false });

    await waitFor(() => expect(container).toBeEmptyDOMElement());
  });

  it('given applied and pending corrections, then it lists both and marks the pending one', async () => {
    serveChanges([applied, pending]);
    renderCard();

    expect(await screen.findByText('Final de 6 a 7')).toBeInTheDocument();
    expect(screen.getByText('Final de 3 a 4')).toBeInTheDocument();
    expect(screen.getByText('Pendiente de autorizar')).toBeInTheDocument();
    expect(screen.getAllByText('Error de carga: la nota oral era 4')).toHaveLength(2);
  });

  it('given the user cannot authorize, then the pending correction has no actions', async () => {
    serveChanges([pending]);
    renderCard({ canAuthorize: false });

    await screen.findByText('Final de 6 a 7');
    expect(screen.queryByRole('button', { name: /Autorizar/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Rechazar/ })).not.toBeInTheDocument();
  });

  it('given the user can authorize, when authorizing, then it posts and confirms', async () => {
    let authorized = false;
    server.use(
      http.get(`${API}/exam-boards/6/grade-changes`, () => HttpResponse.json([pending])),
      http.post(`${API}/exam-boards/6/grade-changes/2/authorize`, () => {
        authorized = true;
        return HttpResponse.json(examBoardGradeChangeFixture({ id: 2, resolvedByPersonId: 9, resolvedByName: 'Dirección', resolvedAt: '2027-02-17T09:00:00' }));
      }),
    );
    const user = userEvent.setup();
    renderCard();

    await user.click(await screen.findByRole('button', { name: 'Autorizar la corrección de Tomás Aguirre' }));

    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Se autorizó la corrección de Tomás Aguirre.'));
    expect(authorized).toBe(true);
  });

  it('given the user rejects, then the reason is required and sent', async () => {
    let body;
    server.use(
      http.get(`${API}/exam-boards/6/grade-changes`, () => HttpResponse.json([pending])),
      http.post(`${API}/exam-boards/6/grade-changes/2/reject`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(examBoardGradeChangeFixture({ id: 2, status: 'REJECTED', resolvedByPersonId: 9, resolvedByName: 'Dirección', resolvedAt: '2027-02-17T09:00:00', resolutionReason: body.reason }));
      }),
    );
    const user = userEvent.setup();
    renderCard();

    await user.click(await screen.findByRole('button', { name: 'Rechazar la corrección de Tomás Aguirre' }));
    const dialog = await screen.findByRole('dialog', { name: 'Rechazar la corrección' });
    expect(within(dialog).getByRole('button', { name: 'Rechazar' })).toBeDisabled();
    await user.type(within(dialog).getByLabelText('Motivo del rechazo'), 'La nota oral estaba bien');
    await user.click(within(dialog).getByRole('button', { name: 'Rechazar' }));

    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Se rechazó la corrección de Tomás Aguirre.'));
    expect(body).toEqual({ reason: 'La nota oral estaba bien' });
  });

  it('given the backend refuses to authorize, then it shows its message', async () => {
    server.use(
      http.get(`${API}/exam-boards/6/grade-changes`, () => HttpResponse.json([pending])),
      http.post(`${API}/exam-boards/6/grade-changes/2/authorize`, () =>
        HttpResponse.json(errorBody('EXAM_BOARD_GRADE_CHANGE_NOT_PENDING'), { status: 409 }),
      ),
    );
    const user = userEvent.setup();
    renderCard();

    await user.click(await screen.findByRole('button', { name: 'Autorizar la corrección de Tomás Aguirre' }));

    await waitFor(() => expect(toastMock.error).toHaveBeenCalledWith('Ese cambio de nota ya fue resuelto.'));
  });

  it('given a rejected correction, then it shows who rejected it and why', async () => {
    serveChanges([{ ...pending, status: 'REJECTED', resolvedByName: 'Dirección', resolutionReason: 'No corresponde' }]);
    renderCard();

    expect(await screen.findByText('Rechazada')).toBeInTheDocument();
    expect(screen.getByText('Rechazada por Dirección: No corresponde')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Autorizar/ })).not.toBeInTheDocument();
  });
});
