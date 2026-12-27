import { describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { examBoardFixture } from '@/test/fixtures/examBoards';
import { PreceptorMesaExamen } from './PreceptorMesaExamen';
import { installFixedClock } from '@/test/fixedClock';

const API = 'http://localhost:8080';

globalThis.ResizeObserver ??= class {
  observe() {}
  unobserve() {}
  disconnect() {}
};

const TRIBUNAL = [
  { id: 11, name: 'Marta Ruiz' },
  { id: 12, name: 'Pablo Sosa' },
];

function mesa(extra = {}) {
  return examBoardFixture({
    id: 6,
    subjectName: 'Didáctica General',
    examDate: '2026-09-02T18:00:00',
    registrationStart: null,
    registrationEnd: null,
    tribunal: TRIBUNAL,
    tribunalInstructorIds: [11, 12],
    ...extra,
  });
}

function anotado(id, finalScore = null) {
  return {
    id,
    studentName: `Alumno ${id}`,
    dni: `${id}`,
    carrera: 'PEI',
    attemptNumber: 1,
    status: 'REGISTERED',
    finalScore,
    enrollmentId: 100 + id,
    enrollmentKind: 'PROGRAM',
    priorCondition: 'REGULAR',
    finalExamEligibility: { eligible: true, reason: null },
    minApprovalGrade: 6,
    gradeItemId: finalScore === null ? null : 500 + id,
    result: finalScore === null ? null : 'PASSED',
  };
}

function mockMesa(board, anotados = []) {
  server.use(
    http.get(`${API}/exam-boards`, () => HttpResponse.json([board])),
    http.get(`${API}/exam-boards/6`, () => HttpResponse.json(board)),
    http.get(`${API}/exam-boards/6/registrations`, () => HttpResponse.json(anotados)),
    http.get(`${API}/instructors`, () =>
      HttpResponse.json([
        { id: 11, name: 'Marta Ruiz' },
        { id: 12, name: 'Pablo Sosa' },
        { id: 13, name: 'Laura Sosa' },
      ]),
    ),
  );
}

async function abrirMesa(user, tab) {
  if (tab) await user.click(await screen.findByRole('button', { name: new RegExp(`^${tab}`) }));
  await user.click(await screen.findByRole('row', { name: /Didáctica General/ }));
}

installFixedClock();

describe('PreceptorMesaExamen: cupo, tribunal y reapertura', () => {
  it('given a closed board without grades, when the director reopens it with a reason, then the reason is sent', async () => {
    mockMesa(mesa({ status: 'CLOSED' }), [anotado(1)]);
    let sent = null;
    server.use(
      http.post(`${API}/exam-boards/6/reopen`, async ({ request }) => {
        sent = await request.json();
        return HttpResponse.json(mesa());
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen role="director" />);

    await abrirMesa(user, 'Cerradas');
    await user.click(await screen.findByRole('button', { name: 'Reabrir' }));
    const dialog = await screen.findByRole('dialog');
    const confirm = within(dialog).getByRole('button', { name: 'Reabrir mesa' });
    expect(confirm).toBeDisabled();
    await user.type(within(dialog).getByLabelText('Motivo'), 'corto');
    expect(confirm).toBeDisabled();
    await user.type(within(dialog).getByLabelText('Motivo'), ' y ahora sí alcanza');
    await user.click(confirm);

    await vi.waitFor(() => expect(sent).toEqual({ reason: 'corto y ahora sí alcanza' }));
  });

  it('given a closed board with grades, then reopen is disabled and says why', async () => {
    mockMesa(mesa({ status: 'CLOSED' }), [anotado(1, 8)]);
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen role="director" />);

    await abrirMesa(user, 'Cerradas');

    const reopen = await screen.findByRole('button', { name: 'Reabrir' });
    expect(reopen).toBeDisabled();
    expect(reopen.parentElement).toHaveAccessibleDescription('No se puede reabrir: hay notas cargadas.');
  });

  it('given a closed board, then a preceptor does not see the reopen button', async () => {
    mockMesa(mesa({ status: 'CLOSED' }), [anotado(1)]);
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user, 'Cerradas');

    await screen.findByText(/Mesa de examen · Didáctica General/);
    expect(screen.queryByRole('button', { name: 'Reabrir' })).not.toBeInTheDocument();
  });

  it('given a scheduled board, when a member is removed after confirming, then the delete is sent', async () => {
    mockMesa(mesa(), [anotado(1)]);
    let called = false;
    server.use(
      http.delete(`${API}/exam-boards/6/tribunal/12`, () => {
        called = true;
        return HttpResponse.json(mesa({ tribunal: [TRIBUNAL[0]] }));
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);
    await user.click(await screen.findByRole('button', { name: 'Quitar a Pablo Sosa' }));
    const dialog = await screen.findByRole('dialog');
    expect(within(dialog).getByText('¿Quitar a Pablo Sosa del tribunal?')).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Quitar' }));

    await vi.waitFor(() => expect(called).toBe(true));
  });

  it('given a scheduled board, when a member is replaced, then the chosen instructor is sent', async () => {
    mockMesa(mesa(), [anotado(1)]);
    let sent = null;
    server.use(
      http.put(`${API}/exam-boards/6/tribunal/12`, async ({ request }) => {
        sent = await request.json();
        return HttpResponse.json(mesa());
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);
    await user.click(await screen.findByRole('button', { name: 'Reemplazar a Pablo Sosa' }));
    const dialog = await screen.findByRole('dialog');
    await user.click(within(dialog).getByRole('combobox'));
    await user.click(await screen.findByRole('option', { name: 'Laura Sosa' }));
    await user.click(within(dialog).getByRole('button', { name: 'Reemplazar' }));

    await vi.waitFor(() => expect(sent).toEqual({ replacementInstructorId: 13 }));
  });

  it('given a board with grades, then removing and replacing the tribunal is disabled', async () => {
    mockMesa(mesa(), [anotado(1, 8)]);
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);

    expect(await screen.findByRole('button', { name: 'Quitar a Pablo Sosa' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Reemplazar a Pablo Sosa' })).toBeDisabled();
  });

  it('given a capacity of 1 with 1 registered, then the board shows Sin cupo', async () => {
    mockMesa(mesa({ capacity: 1 }), [anotado(1)]);
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);

    expect(await screen.findByText('1 de 1')).toBeInTheDocument();
    expect(screen.getByText('Sin cupo')).toBeInTheDocument();
  });

  it('given a scheduled board, when the capacity is saved, then it is sent', async () => {
    mockMesa(mesa(), [anotado(1)]);
    let sent = null;
    server.use(
      http.put(`${API}/exam-boards/6/capacity`, async ({ request }) => {
        sent = await request.json();
        return HttpResponse.json(mesa({ capacity: 30 }));
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);
    await user.click(await screen.findByRole('button', { name: 'Cupo' }));
    const dialog = await screen.findByRole('dialog');
    await user.click(within(dialog).getByLabelText('Sin límite'));
    const input = within(dialog).getByLabelText('Cupo máximo');
    await user.type(input, '30');
    await user.click(within(dialog).getByRole('button', { name: 'Guardar cupo' }));

    await vi.waitFor(() => expect(sent).toEqual({ capacity: 30 }));
  });

  it('given a capacity below the registered count, then saving is blocked with the reason', async () => {
    mockMesa(mesa(), [anotado(1), anotado(2), anotado(3)]);
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);
    await user.click(await screen.findByRole('button', { name: 'Cupo' }));
    const dialog = await screen.findByRole('dialog');
    await user.click(within(dialog).getByLabelText('Sin límite'));
    await user.type(within(dialog).getByLabelText('Cupo máximo'), '2');

    expect(within(dialog).getByText('El cupo no puede ser menor que los 3 inscriptos.')).toBeInTheDocument();
    expect(within(dialog).getByRole('button', { name: 'Guardar cupo' })).toBeDisabled();
  });
});
