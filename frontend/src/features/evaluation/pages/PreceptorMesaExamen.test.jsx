import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { seededPermissionsHandler } from '@/test/mocks/seededPermissionsHandler';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { PreceptorMesaExamen } from './PreceptorMesaExamen';
import { saveBlob } from '@/lib/saveBlob';
import { installFixedClock } from '@/test/fixedClock';

vi.mock('@/lib/saveBlob', () => ({ saveBlob: vi.fn() }));
const toastMock = vi.hoisted(() => ({ error: vi.fn(), success: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: toastMock }));

const API = 'http://localhost:8080';

globalThis.ResizeObserver ??= class {
  observe() {}
  unobserve() {}
  disconnect() {}
};

function mesa(extra = {}) {
  return {
    id: 6,
    subjectId: 1,
    courseSubjectId: 2,
    courseSubjectName: 'Curso',
    termId: 1,
    tribunalInstructorIds: [],
    canceledAt: null,
    cancelReason: null,
    rescheduledFrom: null,
    subjectName: 'Didáctica General',
    examDate: '2026-09-02T18:00:00',
    status: 'SCHEDULED',
    tribunal: [],
    registrationStart: null,
    registrationEnd: null,
    classroom: 'Aula 8',
    registeredCount: null,
    ...extra,
  };
}

function anotado(id, status, finalScore = null) {
  return {
    id,
    studentName: `Alumno ${id}`,
    dni: `${id}`,
    carrera: 'PEI',
    attemptNumber: 1,
    status,
    finalScore,
    enrollmentId: 100 + id,
    enrollmentKind: 'PROGRAM',
    priorCondition: 'REGULAR',
    finalExamEligibility: { eligible: true, reason: null },
    minApprovalGrade: 6,
    gradeItemId: finalScore === null ? null : 500 + id,
    result: finalScore === null ? null : finalScore >= 6 ? 'PASSED' : 'FAILED',
  };
}

async function abrirMesa(user, tab) {
  server.use(http.get(`${API}/instructors`, () => HttpResponse.json([])));
  if (tab) await user.click(await screen.findByRole('button', { name: new RegExp(`^${tab}`) }));
  await user.click(await screen.findByRole('row', { name: /Didáctica General/ }));
}

installFixedClock();

describe('PreceptorMesaExamen', () => {
  it('una mesa cerrada cuenta a quienes rindieron, traduce el estado y muestra la nota de final', async () => {
    const cerrada = mesa({ status: 'CLOSED' });
    server.use(
      http.get(`${API}/exam-boards`, () => HttpResponse.json([cerrada])),
      http.get(`${API}/exam-boards/6`, () => HttpResponse.json(cerrada)),
      http.get(`${API}/exam-boards/6/registrations`, () =>
        HttpResponse.json([anotado(1, 'GRADED', 10), anotado(2, 'GRADED', 4), anotado(3, 'WITHDRAWN'), anotado(4, 'ABSENT')]),
      ),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user, 'Cerradas');

    const inscriptos = (await screen.findByText('Inscriptos')).parentElement;
    expect(within(inscriptos).getByText('3')).toBeInTheDocument();
    expect(screen.getByText('Aprobado')).toBeInTheDocument();
    expect(screen.getByText('Desaprobado')).toBeInTheDocument();
    expect(screen.getByText('Ausente')).toBeInTheDocument();
    expect(screen.queryByText('ABSENT')).not.toBeInTheDocument();
    expect(screen.queryByText('GRADED')).not.toBeInTheDocument();
    expect(screen.getByText('10')).toBeInTheDocument();
  });

  it('shows the tribunal teacher the sheet to load grades without the management buttons', async () => {
    const pasada = mesa({ examDate: '2020-01-10T18:00:00' });
    server.use(
      http.get(`${API}/exam-boards`, () => HttpResponse.json([pasada])),
      http.get(`${API}/exam-boards/6`, () => HttpResponse.json(pasada)),
      http.get(`${API}/exam-boards/6/registrations`, () => HttpResponse.json([anotado(1, 'REGISTERED')])),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen role="docente" />);

    await abrirMesa(user);

    expect(await screen.findByLabelText('Nota del final de Alumno 1')).toBeEnabled();
    expect(screen.queryByRole('button', { name: 'Cerrar acta' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Cancelar mesa' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Dar de baja a/ })).not.toBeInTheDocument();
  });

  it('shows the exam certificates section to the teacher once the board is closed', async () => {
    const closed = mesa({ examDate: '2020-01-10T18:00:00', status: 'CLOSED' });
    server.use(
      seededPermissionsHandler('DOCENTE'),
      http.get(`${API}/exam-boards`, () => HttpResponse.json([closed])),
      http.get(`${API}/exam-boards/6`, () => HttpResponse.json(closed)),
      http.get(`${API}/exam-boards/6/registrations`, () => HttpResponse.json([anotado(1, 'REGISTERED')])),
      http.get(`${API}/exam-boards/6/exam-certificates/candidates`, () => HttpResponse.json([])),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen role="docente" />);

    await abrirMesa(user, 'Cerradas');

    expect(await screen.findByRole('heading', { name: 'Constancias de examen' })).toBeInTheDocument();
    expect(await screen.findByText('Todavía no hay presentes')).toBeInTheDocument();
  });

  it.each([
    ['when the exam date passed but the record is still open', 'docente', { examDate: '2020-01-10T18:00:00' }, undefined],
    ['before the exam', 'docente', { examDate: '2099-11-20T18:00:00' }, undefined],
    ['to the preceptor even when closed', 'preceptor', { examDate: '2020-01-10T18:00:00', status: 'CLOSED' }, 'Cerradas'],
    ['when the board is canceled', 'docente', { examDate: '2020-01-10T18:00:00', status: 'CANCELED', cancelReason: 'Sin quórum' }, 'Canceladas'],
  ])('does not show the exam certificates section %s', async (_label, role, extra, tab) => {
    const board = mesa(extra);
    server.use(
      seededPermissionsHandler('DIRECTOR'),
      http.get(`${API}/exam-boards`, () => HttpResponse.json([board])),
      http.get(`${API}/exam-boards/6`, () => HttpResponse.json(board)),
      http.get(`${API}/exam-boards/6/registrations`, () => HttpResponse.json([])),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen role={role} />);

    await abrirMesa(user, tab);

    await screen.findByText('Alumnos anotados');
    expect(screen.queryByRole('heading', { name: 'Constancias de examen' })).not.toBeInTheDocument();
  });

  it.each(['administrativo', 'director'])('shows the exam certificates section to the %s once the board is closed', async (role) => {
    const closed = mesa({ examDate: '2020-01-10T18:00:00', status: 'CLOSED' });
    server.use(
      seededPermissionsHandler(role.toUpperCase()),
      http.get(`${API}/exam-boards`, () => HttpResponse.json([closed])),
      http.get(`${API}/exam-boards/6`, () => HttpResponse.json(closed)),
      http.get(`${API}/exam-boards/6/registrations`, () => HttpResponse.json([])),
      http.get(`${API}/exam-boards/6/exam-certificates/candidates`, () => HttpResponse.json([])),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen role={role} />);

    await abrirMesa(user, 'Cerradas');

    expect(await screen.findByRole('heading', { name: 'Constancias de examen' })).toBeInTheDocument();
  });

  it('shows the preceptor the sheet read only and keeps the management buttons', async () => {
    const pasada = mesa({ examDate: '2020-01-10T18:00:00' });
    server.use(
      http.get(`${API}/exam-boards`, () => HttpResponse.json([pasada])),
      http.get(`${API}/exam-boards/6`, () => HttpResponse.json(pasada)),
      http.get(`${API}/exam-boards/6/registrations`, () => HttpResponse.json([anotado(1, 'REGISTERED')])),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);

    expect(await screen.findByRole('button', { name: 'Cerrar acta' })).toBeEnabled();
    expect(screen.queryByLabelText('Nota del final de Alumno 1')).not.toBeInTheDocument();
  });

  describe('list', () => {
    const scheduled = mesa({ registeredCount: 4, classroom: 'Aula 8' });
    const closed = mesa({ id: 7, status: 'CLOSED', subjectName: 'Historia', examDate: '2026-07-01T09:30:00', registeredCount: 12, classroom: null });
    const canceled = mesa({ id: 8, status: 'CANCELED', subjectName: 'Pedagogía', registeredCount: 0 });

    function serveList(boards) {
      server.use(http.get(`${API}/exam-boards`, () => HttpResponse.json(boards)));
    }

    it('shows the tribunal subtitle to the teacher', async () => {
      serveList([scheduled]);
      renderWithProviders(<PreceptorMesaExamen role="docente" />);

      expect(await screen.findByText('Mesas en las que sos parte del tribunal.')).toBeInTheDocument();
      expect(screen.queryByText('Llamados agendados, cerrados y cancelados.')).not.toBeInTheDocument();
    });

    it('shows the title, the subtitle and the new board button above the segmented filter', async () => {
      serveList([scheduled, closed, canceled]);
      renderWithProviders(<PreceptorMesaExamen />);

      expect(await screen.findByRole('heading', { level: 1, name: 'Mesas de examen' })).toBeInTheDocument();
      expect(screen.getByText('Llamados agendados, cerrados y cancelados.')).toBeInTheDocument();
      expect(await screen.findByRole('link', { name: 'Nuevo llamado' })).toBeInTheDocument();
      expect(screen.getByRole('group', { name: 'Filtrar por estado' })).not.toContainElement(screen.getByRole('link', { name: 'Nuevo llamado' }));
    });

    it('counts every state in the segmented filter and starts on all the boards', async () => {
      serveList([scheduled, closed, canceled]);
      renderWithProviders(<PreceptorMesaExamen />);

      const filter = await screen.findByRole('group', { name: 'Filtrar por estado' });
      await waitFor(() => expect(within(filter).getByRole('button', { name: /^Todas/ })).toHaveTextContent('3'));
      expect(within(filter).getByRole('button', { name: /^Todas/ })).toHaveAttribute('aria-pressed', 'true');
      expect(within(filter).getByRole('button', { name: /^Agendadas/ })).toHaveTextContent('1');
      expect(within(filter).getByRole('button', { name: /^Cerradas/ })).toHaveTextContent('1');
      expect(within(filter).getByRole('button', { name: /^Canceladas/ })).toHaveTextContent('1');
    });

    it('lists the boards in a table with subject, date and time, classroom, registered count and state', async () => {
      serveList([scheduled, closed]);
      renderWithProviders(<PreceptorMesaExamen />);

      const table = await screen.findByRole('table');
      ['Materia', 'Fecha y hora', 'Aula', 'Inscriptos', 'Estado'].forEach((name) =>
        expect(within(table).getByRole('columnheader', { name: new RegExp(name) })).toBeInTheDocument(),
      );
      const historia = within(table).getByRole('row', { name: /Historia/ });
      expect(historia).toHaveTextContent('01/07/2026 09:30');
      expect(historia).toHaveTextContent('12');
      expect(historia).toHaveTextContent('Cerrada');
      expect(within(table).getByRole('row', { name: /Didáctica General/ })).toHaveTextContent('Aula 8');
      expect(screen.getByText(/Mostrando 1/)).toBeInTheDocument();
    });

    it('narrows the table to the chosen state', async () => {
      serveList([scheduled, closed, canceled]);
      const user = userEvent.setup();
      renderWithProviders(<PreceptorMesaExamen />);

      await user.click(await screen.findByRole('button', { name: /^Cerradas/ }));

      expect(await screen.findByRole('row', { name: /Historia/ })).toBeInTheDocument();
      expect(screen.queryByRole('row', { name: /Didáctica General/ })).not.toBeInTheDocument();
      expect(screen.queryByRole('row', { name: /Pedagogía/ })).not.toBeInTheDocument();
    });

    it('searches by subject outside of the table box', async () => {
      serveList([scheduled, closed, canceled]);
      const user = userEvent.setup();
      renderWithProviders(<PreceptorMesaExamen />);

      const search = await screen.findByRole('searchbox', { name: 'Buscar mesas' });
      await user.type(search, 'pedagogia');

      await waitFor(() => expect(screen.queryByRole('row', { name: /Historia/ })).not.toBeInTheDocument());
      expect(screen.getByRole('row', { name: /Pedagogía/ })).toBeInTheDocument();
      expect(screen.getByRole('table')).not.toContainElement(search);
    });

    it('shows a filtered empty state with a way back when the search matches nothing', async () => {
      serveList([scheduled]);
      const user = userEvent.setup();
      renderWithProviders(<PreceptorMesaExamen />);

      await user.type(await screen.findByRole('searchbox', { name: 'Buscar mesas' }), 'zzz');

      expect(await screen.findByText('Ninguna mesa coincide')).toBeInTheDocument();
      await user.click(screen.getByRole('button', { name: 'Limpiar filtros' }));
      expect(await screen.findByRole('row', { name: /Didáctica General/ })).toBeInTheDocument();
    });

    it('keeps the new board button and the filter when a state has no boards', async () => {
      serveList([scheduled]);
      const user = userEvent.setup();
      renderWithProviders(<PreceptorMesaExamen />);

      await user.click(await screen.findByRole('button', { name: /^Canceladas/ }));

      expect(await screen.findByText('Todavía no hay mesas canceladas')).toBeInTheDocument();
      expect(await screen.findByRole('link', { name: 'Nuevo llamado' })).toBeInTheDocument();
      expect(screen.getByRole('group', { name: 'Filtrar por estado' })).toBeInTheDocument();
    });

    it('opens the board detail when the row is clicked and goes back to the list', async () => {
      serveList([scheduled]);
      server.use(
        http.get(`${API}/instructors`, () => HttpResponse.json([])),
        http.get(`${API}/exam-boards/6`, () => HttpResponse.json(scheduled)),
        http.get(`${API}/exam-boards/6/registrations`, () => HttpResponse.json([anotado(1, 'REGISTERED')])),
      );
      const user = userEvent.setup();
      renderWithProviders(<PreceptorMesaExamen />);

      await user.click(await screen.findByRole('row', { name: /Didáctica General/ }));

      expect(await screen.findByRole('heading', { name: /Mesa de examen · Didáctica General/ })).toBeInTheDocument();
      expect(screen.queryByRole('table', { name: /Materia/ })).not.toBeInTheDocument();
      await user.click(screen.getByRole('link', { name: /Volver a Mesas de examen/ }));
      expect(await screen.findByRole('row', { name: /Didáctica General/ })).toBeInTheDocument();
    });
  });

  it('no deja cerrar el acta antes de la fecha del examen', async () => {
    const futura = mesa({ examDate: '2099-11-20T18:00:00' });
    server.use(
      http.get(`${API}/exam-boards`, () => HttpResponse.json([futura])),
      http.get(`${API}/exam-boards/6`, () => HttpResponse.json(futura)),
      http.get(`${API}/exam-boards/6/registrations`, () => HttpResponse.json([])),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);

    expect(await screen.findByRole('button', { name: 'Cerrar acta' })).toBeDisabled();
    expect(screen.getAllByText(/El acta se cierra después del examen/).length).toBeGreaterThan(0);
  });

  it('avisa cuántos anotados siguen sin nota antes de confirmar el cierre del acta', async () => {
    const pasada = mesa({ examDate: '2020-01-10T18:00:00' });
    server.use(
      http.get(`${API}/exam-boards`, () => HttpResponse.json([pasada])),
      http.get(`${API}/exam-boards/6`, () => HttpResponse.json(pasada)),
      http.get(`${API}/exam-boards/6/registrations`, () =>
        HttpResponse.json([anotado(1, 'REGISTERED'), anotado(2, 'REGISTERED'), anotado(3, 'GRADED', 7)]),
      ),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);
    await user.click(await screen.findByRole('button', { name: 'Cerrar acta' }));

    expect(await screen.findByText(/Hay 2 alumnos anotados sin nota/)).toBeInTheDocument();
    expect(screen.getByText(/no se puede deshacer/)).toBeInTheDocument();
  });

  it('no muestra la advertencia de notas si todos los anotados tienen nota', async () => {
    const pasada = mesa({ examDate: '2020-01-10T18:00:00' });
    server.use(
      http.get(`${API}/exam-boards`, () => HttpResponse.json([pasada])),
      http.get(`${API}/exam-boards/6`, () => HttpResponse.json(pasada)),
      http.get(`${API}/exam-boards/6/registrations`, () => HttpResponse.json([anotado(3, 'GRADED', 7)])),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);
    await user.click(await screen.findByRole('button', { name: 'Cerrar acta' }));

    await screen.findByText('¿Cerrar el acta de esta mesa?');
    expect(screen.queryByText(/sin nota/)).not.toBeInTheDocument();
  });

  it('traduce el error al dar de baja una inscripción', async () => {
    const pasada = mesa({ examDate: '2020-01-10T18:00:00' });
    server.use(
      http.get(`${API}/exam-boards`, () => HttpResponse.json([pasada])),
      http.get(`${API}/exam-boards/6`, () => HttpResponse.json(pasada)),
      http.get(`${API}/exam-boards/6/registrations`, () => HttpResponse.json([anotado(1, 'REGISTERED')])),
      http.post(`${API}/exam-board-registrations/1/withdraw`, () =>
        HttpResponse.json(errorBody('EXAM_BOARD_REGISTRATION_NOT_WITHDRAWABLE'), { status: 409 }),
      ),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);
    await user.click(await screen.findByRole('button', { name: 'Dar de baja a Alumno 1' }));

    await vi.waitFor(() => expect(toastMock.error).toHaveBeenCalledWith('Esta inscripción ya no se puede dar de baja.'));
  });
  function mockMesa(m, anotados) {
    server.use(
      http.get(`${API}/exam-boards`, () => HttpResponse.json([m])),
      http.get(`${API}/exam-boards/6`, () => HttpResponse.json(m)),
      http.get(`${API}/exam-boards/6/registrations`, () => HttpResponse.json(anotados)),
    );
  }

  it('bloquea reprogramar y cancelar con un texto visible si algún anotado tiene nota final', async () => {
    mockMesa(mesa(), [anotado(1, 'REGISTERED', 8)]);
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);

    expect(await screen.findByRole('button', { name: 'Reprogramar' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Cancelar mesa' })).toBeDisabled();
    expect(screen.getByText(/no se puede reprogramar ni cancelar la mesa/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reprogramar' }).parentElement).toHaveAccessibleDescription('Hay alumnos con nota final cargada.');
  });

  it('reprograma en dos pasos mostrando la tabla Hoy, Nuevo y Diferencia', async () => {
    mockMesa(mesa(), [anotado(1, 'REGISTERED')]);
    let enviado = null;
    server.use(
      http.post(`${API}/exam-boards/6/reschedule`, async ({ request }) => {
        enviado = await request.json();
        return HttpResponse.json(mesa());
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);
    await user.click(await screen.findByRole('button', { name: 'Reprogramar' }));
    const dialogo = await screen.findByRole('dialog');
    expect(within(dialogo).getByRole('button', { name: 'Revisar cambios' })).toBeDisabled();

    const fecha = within(dialogo).getByLabelText('Fecha y hora del examen');
    await user.clear(fecha);
    await user.type(fecha, '2026-09-09T18:00');
    await user.click(within(dialogo).getByRole('button', { name: 'Revisar cambios' }));

    expect(within(dialogo).getByText('Hoy')).toBeInTheDocument();
    expect(within(dialogo).getByText('Nuevo')).toBeInTheDocument();
    expect(within(dialogo).getByText('Diferencia')).toBeInTheDocument();
    expect(within(dialogo).getByText('+7 días')).toBeInTheDocument();

    await user.click(within(dialogo).getByRole('button', { name: 'Confirmar reprogramación' }));

    await vi.waitFor(() => expect(enviado).toMatchObject({ examDate: '2026-09-09T18:00:00', classroom: 'Aula 8' }));
  });

  it('traduce el error de fecha en feriado al reprogramar', async () => {
    mockMesa(mesa(), []);
    server.use(
      http.post(`${API}/exam-boards/6/reschedule`, () => HttpResponse.json(errorBody('EXAM_DATE_ON_HOLIDAY'), { status: 422 })),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);
    await user.click(await screen.findByRole('button', { name: 'Reprogramar' }));
    const dialogo = await screen.findByRole('dialog');
    const fecha = within(dialogo).getByLabelText('Fecha y hora del examen');
    await user.clear(fecha);
    await user.type(fecha, '2026-09-09T18:00');
    await user.click(within(dialogo).getByRole('button', { name: 'Revisar cambios' }));
    await user.click(within(dialogo).getByRole('button', { name: 'Confirmar reprogramación' }));

    await vi.waitFor(() =>
      expect(toastMock.error).toHaveBeenCalledWith('La fecha elegida es feriado o no es un día hábil. Elegí otra fecha.'),
    );
  });

  it('exige un motivo para cancelar y lo envía al backend', async () => {
    mockMesa(mesa(), [anotado(1, 'REGISTERED')]);
    let enviado = null;
    server.use(
      http.post(`${API}/exam-boards/6/cancel`, async ({ request }) => {
        enviado = await request.json();
        return HttpResponse.json(mesa({ status: 'CANCELED' }));
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);
    await user.click(await screen.findByRole('button', { name: 'Cancelar mesa' }));
    const dialogo = await screen.findByRole('dialog');
    const confirmar = within(dialogo).getByRole('button', { name: 'Cancelar mesa' });
    expect(confirmar).toBeDisabled();

    await user.type(within(dialogo).getByLabelText('Motivo de la cancelación'), 'Paro docente');
    await user.click(confirmar);

    await vi.waitFor(() => expect(enviado).toEqual({ reason: 'Paro docente' }));
  });

  it('traduce el error cuando la mesa ya tiene notas al cancelar', async () => {
    mockMesa(mesa(), []);
    server.use(http.post(`${API}/exam-boards/6/cancel`, () => HttpResponse.json(errorBody('EXAM_BOARD_HAS_GRADES'), { status: 409 })));
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user);
    await user.click(await screen.findByRole('button', { name: 'Cancelar mesa' }));
    const dialogo = await screen.findByRole('dialog');
    await user.type(within(dialogo).getByLabelText('Motivo de la cancelación'), 'Paro');
    await user.click(within(dialogo).getByRole('button', { name: 'Cancelar mesa' }));

    await vi.waitFor(() =>
      expect(toastMock.error).toHaveBeenCalledWith('Hay alumnos con nota final cargada: no se puede reprogramar ni cancelar la mesa.'),
    );
  });

  it('en la pestaña Canceladas muestra la mesa como Cancelada, con su motivo y sin acciones', async () => {
    const cancelada = mesa({ status: 'CANCELED', cancelReason: 'Paro docente', canceledAt: '2026-08-20T10:00:00' });
    server.use(
      http.get(`${API}/exam-boards`, () => HttpResponse.json([cancelada])),
      http.get(`${API}/exam-boards/6`, () => HttpResponse.json(cancelada)),
      http.get(`${API}/exam-boards/6/registrations`, () => HttpResponse.json([anotado(1, 'WITHDRAWN')])),
    );
    const user = userEvent.setup();
    renderWithProviders(<PreceptorMesaExamen />);

    await abrirMesa(user, 'Canceladas');

    expect(await screen.findByText('Paro docente')).toBeInTheDocument();
    expect(screen.getAllByText('Cancelada').length).toBeGreaterThan(0);
    expect(screen.getByRole('button', { name: 'Reprogramar' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Cancelar mesa' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Cancelar mesa' }).parentElement).toHaveAccessibleDescription('Solo se puede cambiar una mesa programada.');
    expect((await screen.findByRole('button', { name: 'Inscribir a mano' })).parentElement).toHaveAccessibleDescription('La mesa está cancelada.');
  });

  describe('acta download', () => {
    function serveBoard(board) {
      server.use(
        http.get(`${API}/exam-boards`, () => HttpResponse.json([board])),
        http.get(`${API}/exam-boards/6`, () => HttpResponse.json(board)),
        http.get(`${API}/exam-boards/6/registrations`, () => HttpResponse.json([])),
        http.get(`${API}/exam-boards/6/exam-certificates/candidates`, () => HttpResponse.json([])),
      );
    }

    it.each(['preceptor', 'administrativo', 'docente', 'director'])('shows %s the acta button and saves the PDF with the server filename', async (role) => {
      vi.mocked(saveBlob).mockClear();
      serveBoard(mesa({ status: 'CLOSED' }));
      server.use(
        http.get(`${API}/exam-boards/6/acta`, () =>
          new HttpResponse(new Uint8Array([0x25, 0x50, 0x44, 0x46]), {
            headers: { 'Content-Type': 'application/pdf', 'Content-Disposition': 'attachment; filename="acta-mesa-6.pdf"' },
          }),
        ),
      );
      const user = userEvent.setup();
      renderWithProviders(<PreceptorMesaExamen role={role} />);

      await abrirMesa(user, 'Cerradas');
      await user.click(await screen.findByRole('button', { name: 'Descargar acta' }));

      await waitFor(() => expect(saveBlob).toHaveBeenCalledTimes(1));
      expect(saveBlob.mock.calls[0][1]).toBe('acta-mesa-6.pdf');
    });

    it('given the Excel button, when clicked, then it asks the acta in xlsx and saves it', async () => {
      vi.mocked(saveBlob).mockClear();
      serveBoard(mesa({ status: 'CLOSED' }));
      let requestedFormat = null;
      server.use(
        http.get(`${API}/exam-boards/6/acta`, ({ request }) => {
          requestedFormat = new URL(request.url).searchParams.get('format');
          return new HttpResponse(new Uint8Array([0x50, 0x4b]), {
            headers: {
              'Content-Type': 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
              'Content-Disposition': 'attachment; filename="acta-mesa-6.xlsx"',
            },
          });
        }),
      );
      const user = userEvent.setup();
      renderWithProviders(<PreceptorMesaExamen role="preceptor" />);

      await abrirMesa(user, 'Cerradas');
      await user.click(await screen.findByRole('button', { name: 'Descargar Excel' }));

      await waitFor(() => expect(saveBlob).toHaveBeenCalledTimes(1));
      expect(requestedFormat).toBe('xlsx');
      expect(saveBlob.mock.calls[0][1]).toBe('acta-mesa-6.xlsx');
    });

    it('given a registration with a final awaiting authorization, then closing the acta is disabled with the reason', async () => {
      serveBoard(mesa());
      server.use(
        http.get(`${API}/exam-boards/6/registrations`, () =>
          HttpResponse.json([{ ...anotado(1, 'REGISTERED'), writtenScore: 6, oralScore: 7, pendingFinalScore: 7, pendingFinalChangeId: 40 }]),
        ),
      );
      const user = userEvent.setup();
      renderWithProviders(<PreceptorMesaExamen role="preceptor" />);

      await abrirMesa(user);

      expect(await screen.findByRole('button', { name: 'Cerrar acta' })).toBeDisabled();
      expect(await screen.findByText('Hay notas pendientes de autorizar')).toBeInTheDocument();
    });

    it('given a closed board with a pending correction and the permission, then Dirección sees the actions to authorize', async () => {
      serveBoard(mesa({ status: 'CLOSED' }));
      server.use(
        http.get(`${API}/exam-boards/6/grade-changes`, () =>
          HttpResponse.json([
            {
              id: 2, registrationId: 1, studentName: 'Alumno 1', field: 'FINAL', previousScore: 6, newScore: 7, status: 'PENDING_AUTHORIZATION',
              reason: 'Error de carga', actorPersonId: 5, actorName: 'Pablo Ledesma', changedAt: '2027-02-16T10:00:00',
              resolvedByPersonId: null, resolvedByName: null, resolvedAt: null, resolutionReason: null,
            },
          ]),
        ),
      );
      const user = userEvent.setup();
      renderWithProviders(<PreceptorMesaExamen role="director" />);

      await abrirMesa(user, 'Cerradas');

      expect(await screen.findByRole('button', { name: 'Autorizar la corrección de Alumno 1' })).toBeInTheDocument();
    });

    it('given a closed board and a user without the authorize permission, then the pending correction has no actions', async () => {
      serveBoard(mesa({ status: 'CLOSED' }));
      server.use(
        http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['evaluation.read_exam_boards'] })),
        http.get(`${API}/exam-boards/6/grade-changes`, () =>
          HttpResponse.json([
            {
              id: 2, registrationId: 1, studentName: 'Alumno 1', field: 'FINAL', previousScore: 6, newScore: 7, status: 'PENDING_AUTHORIZATION',
              reason: 'Error de carga', actorPersonId: 5, actorName: 'Pablo Ledesma', changedAt: '2027-02-16T10:00:00',
              resolvedByPersonId: null, resolvedByName: null, resolvedAt: null, resolutionReason: null,
            },
          ]),
        ),
      );
      const user = userEvent.setup();
      renderWithProviders(<PreceptorMesaExamen role="director" />);

      await abrirMesa(user, 'Cerradas');

      await screen.findByText('Final de 6 a 7');
      expect(screen.queryByRole('button', { name: /Autorizar la corrección/ })).not.toBeInTheDocument();
    });

    it('hides the acta button when the board is canceled', async () => {
      serveBoard(mesa({ status: 'CANCELED', cancelReason: 'Sin quórum' }));
      const user = userEvent.setup();
      renderWithProviders(<PreceptorMesaExamen />);

      await abrirMesa(user, 'Canceladas');

      await screen.findByText('Mesa cancelada');
      expect(screen.queryByRole('button', { name: 'Descargar acta' })).not.toBeInTheDocument();
    });

    it('shows the backend error when the acta cannot be generated', async () => {
      serveBoard(mesa());
      server.use(http.get(`${API}/exam-boards/6/acta`, () => HttpResponse.json(errorBody('EXAM_BOARD_NOT_FOUND'), { status: 404 })));
      const user = userEvent.setup();
      renderWithProviders(<PreceptorMesaExamen />);

      await abrirMesa(user);
      await user.click(await screen.findByRole('button', { name: 'Descargar acta' }));

      await waitFor(() => expect(toastMock.error).toHaveBeenCalled());
    });
  });
});
