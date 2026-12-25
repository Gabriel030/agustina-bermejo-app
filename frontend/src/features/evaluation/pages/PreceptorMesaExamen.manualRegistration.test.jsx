import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { examBoardFixture } from '@/test/fixtures/examBoards';
import { errorBody } from '@/test/fixtures/errors';
import { installFixedClock } from '@/test/fixedClock';
import { manualRegistrationFixture } from '@/test/mocks/examBoardTribunalHandlers';
import { PreceptorMesaExamen } from './PreceptorMesaExamen';

const API = 'http://localhost:8080';

const toast = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast }));

globalThis.ResizeObserver ??= class {
  observe() {}
  unobserve() {}
  disconnect() {}
};

function registration(id, extra = {}) {
  return {
    id,
    studentName: `Alumno ${id}`,
    dni: `${id}`,
    carrera: 'PEI',
    attemptNumber: 1,
    status: 'REGISTERED',
    finalScore: null,
    enrollmentId: 100 + id,
    enrollmentKind: 'PROGRAM',
    priorCondition: 'REGULAR',
    finalExamEligibility: { eligible: true, reason: null },
    minApprovalGrade: 6,
    gradeItemId: null,
    result: null,
    ...extra,
  };
}

function mockBoard(board, registrations) {
  server.use(
    http.get(`${API}/exam-boards`, () => HttpResponse.json([board])),
    http.get(`${API}/exam-boards/6`, () => HttpResponse.json(board)),
    http.get(`${API}/exam-boards/6/registrations`, () => HttpResponse.json(registrations)),
    http.get(`${API}/instructors`, () => HttpResponse.json([{ id: 11, name: 'Ana Pérez' }])),
  );
}

function mockPermissions(codes) {
  server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: codes })));
}

async function openBoard(user) {
  await user.click(await screen.findByRole('row', { name: /Didáctica General/ }));
}

installFixedClock();

const SCHEDULED = examBoardFixture({ id: 6, subjectName: 'Didáctica General', examDate: '2026-09-02T18:00:00', registrationStart: null, registrationEnd: null });

describe('PreceptorMesaExamen: manual registration', () => {
  it('given a manual registration, then its row shows the manual with reason pill', async () => {
    mockBoard(SCHEDULED, [registration(1, { manualRegistration: manualRegistrationFixture() }), registration(2)]);
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await openBoard(user);

    expect(await screen.findAllByText('Manual · con motivo')).toHaveLength(1);
  });

  it('given the manage permission, when registering by hand with a reason, then the request carries reason and skipped checks', async () => {
    mockBoard(SCHEDULED, [registration(1)]);
    let sent = null;
    server.use(
      http.post(`${API}/exam-boards/6/manual-registrations`, async ({ request }) => {
        sent = await request.json();
        return HttpResponse.json({ id: 501, examBoardId: 6, enrollmentId: 900, status: 'REGISTERED' }, { status: 201 });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await openBoard(user);
    await user.click(await screen.findByRole('button', { name: 'Inscribir a mano' }));
    const dialog = await screen.findByRole('dialog');
    await user.type(within(dialog).getByLabelText(/Alumno/), 'Quin');
    await user.click(await within(dialog).findByRole('button', { name: /Elegir a Quintanilla, Zulema/ }));
    await user.click(within(dialog).getByRole('checkbox', { name: /Ventana de inscripción/ }));
    await user.type(within(dialog).getByLabelText(/Motivo/), 'Presentó la documentación fuera de término');
    await user.click(within(dialog).getByRole('button', { name: 'Inscribir' }));

    await waitFor(() =>
      expect(sent).toEqual({ programSectionEnrollmentId: 900, reason: 'Presentó la documentación fuera de término', skippedChecks: ['REGISTRATION_WINDOW'] }),
    );
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(toast.success).toHaveBeenCalledWith('Alumno inscripto a mano.');
  });

  it('given the server rejects the registration, then the dialog stays open with the message', async () => {
    mockBoard(SCHEDULED, [registration(1)]);
    server.use(
      http.post(`${API}/exam-boards/6/manual-registrations`, () =>
        HttpResponse.json(errorBody('EXAM_BOARD_REGISTRATION_WINDOW_CLOSED'), { status: 409 }),
      ),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await openBoard(user);
    await user.click(await screen.findByRole('button', { name: 'Inscribir a mano' }));
    const dialog = await screen.findByRole('dialog');
    await user.type(within(dialog).getByLabelText(/Alumno/), 'Quin');
    await user.click(await within(dialog).findByRole('button', { name: /Elegir a Quintanilla, Zulema/ }));
    await user.type(within(dialog).getByLabelText(/Motivo/), 'Motivo');
    await user.click(within(dialog).getByRole('button', { name: 'Inscribir' }));

    expect(await within(dialog).findByText('Ya no se puede inscribir a esta mesa de examen.')).toBeInTheDocument();
  });

  it('given no manage permission, then the manual registration and the tribunal editor are not offered', async () => {
    mockPermissions(['evaluation.read_exam_boards']);
    mockBoard(SCHEDULED, [registration(1)]);
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await openBoard(user);

    expect(await screen.findByText('Para cambiar el tribunal hace falta el permiso de gestión de mesas.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Inscribir a mano' })).not.toBeInTheDocument();
    expect(screen.queryByLabelText(/Presidente/)).not.toBeInTheDocument();
  });

  it('given a closed board, then manual registration is disabled with the reason', async () => {
    mockBoard({ ...SCHEDULED, status: 'CLOSED' }, [registration(1)]);
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await user.click(await screen.findByRole('button', { name: /^Cerradas/ }));
    await openBoard(user);

    const button = await screen.findByRole('button', { name: 'Inscribir a mano' });
    expect(button).toBeDisabled();
    expect(button.parentElement).toHaveAccessibleDescription('El acta ya está cerrada.');
  });
});
