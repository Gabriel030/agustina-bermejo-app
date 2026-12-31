import { afterEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import {
  myPermissionsHandler,
  recordTeacherAttendanceHandler,
  sectionInstructorsHandler,
  teacherAttendanceListHandler,
  teacherAttendanceRecord,
} from '@/test/mocks/teacherAttendanceHandlers';
import { ClassBookPage } from '@/features/attendance/pages/ClassBookPage';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: { success: vi.fn(), error: vi.fn(), warning: vi.fn() } }));

const API = 'http://localhost:8080';
const READ = 'attendance.read_teacher';
const RECORD = 'attendance.record_teacher';

function entry(overrides) {
  return {
    classSessionId: 1,
    classDate: '2026-12-14',
    startTime: '19:00:00',
    endTime: '21:00:00',
    classroom: 'Aula 3',
    instructorName: 'Paula Ríos',
    status: 'COMPLETED',
    topic: 'Límites laterales',
    observations: '',
    withoutTopic: false,
    canceled: false,
    ...overrides,
  };
}

const items = [
  entry({ classSessionId: 1 }),
  entry({ classSessionId: 2, classDate: '2026-12-16', topic: '', withoutTopic: true }),
  entry({ classSessionId: 3, classDate: '2026-12-18', topic: '', withoutTopic: true, canceled: true }),
];

const justified = teacherAttendanceRecord({ classSessionId: 1, status: 'JUSTIFIED', justificationReason: 'Licencia por enfermedad.' });
const late = teacherAttendanceRecord({ classSessionId: 1, status: 'LATE', arrivalTime: '19:20:00' });

function stubBook() {
  server.use(http.get(`${API}/program-sections/:id/class-book`, () => HttpResponse.json({ items, totalElements: items.length, page: 0, size: 200 })));
}

function renderBook(role) {
  return renderWithProviders(
    <Routes>
      <Route path={`${role}/libro-de-temas/:sectionId`} element={<ClassBookPage />} />
    </Routes>,
    { route: `/${role}/libro-de-temas/5` },
  );
}

async function openClass(label) {
  await userEvent.click(await screen.findByRole('button', { name: new RegExp(`Abrir clase del ${label}`) }));
  return screen.findByRole('dialog');
}

afterEach(() => vi.clearAllMocks());

describe('ClassBookPage teacher attendance', () => {
  it('givenPreceptor_whenJustifyingTheTeacher_thenSendsTheReasonWithoutArrivalTime', async () => {
    stubBook();
    let sent = null;
    server.use(
      myPermissionsHandler([READ, RECORD]),
      teacherAttendanceListHandler({ 1: [teacherAttendanceRecord()] }),
      sectionInstructorsHandler(),
      recordTeacherAttendanceHandler((request) => {
        sent = request;
      }),
    );
    renderBook('preceptor');
    expect(await screen.findByRole('columnheader', { name: 'Asistencia docente' })).toBeInTheDocument();
    expect(await screen.findByText('Sin registrar')).toBeInTheDocument();

    const sheet = await openClass('mié 16/12');
    const save = await within(sheet).findByRole('button', { name: 'Guardar asistencia' });
    expect(save).toBeDisabled();
    await userEvent.click(within(sheet).getByRole('combobox', { name: /Estado de/ }));
    await userEvent.click(await screen.findByRole('option', { name: 'Justificada' }));
    expect(within(sheet).getByText(/Si nadie dictó la clase, cancelala/)).toBeInTheDocument();
    expect(save).toBeDisabled();
    await userEvent.type(within(sheet).getByLabelText('Motivo de la justificación'), 'Licencia por enfermedad.');
    await userEvent.click(save);

    await waitFor(() => expect(sent).not.toBeNull());
    expect(sent.params).toEqual({ id: '2', instructorId: '7' });
    expect(sent.body).toEqual({ status: 'JUSTIFIED', arrivalTime: '', justificationReason: 'Licencia por enfermedad.' });
    expect(toast.success).toHaveBeenCalledWith('Asistencia del docente guardada.');
  });

  it('givenPreceptor_whenMarkingTheTeacherLate_thenRequiresAndSendsTheArrivalTime', async () => {
    stubBook();
    let sent = null;
    server.use(
      myPermissionsHandler([READ, RECORD]),
      teacherAttendanceListHandler({ 1: [teacherAttendanceRecord()] }),
      sectionInstructorsHandler(),
      recordTeacherAttendanceHandler((request) => {
        sent = request;
      }),
    );
    renderBook('preceptor');

    const sheet = await openClass('lun 14/12');
    const status = await within(sheet).findByRole('combobox', { name: /Estado de/ });
    expect(status).toHaveTextContent('Presente');
    await userEvent.click(status);
    await userEvent.click(await screen.findByRole('option', { name: 'Tarde' }));
    const save = within(sheet).getByRole('button', { name: 'Guardar asistencia' });
    expect(save).toBeDisabled();
    fireEvent.change(within(sheet).getByLabelText('Hora de llegada'), { target: { value: '19:20' } });
    await userEvent.click(save);

    await waitFor(() => expect(sent?.body).toEqual({ status: 'LATE', arrivalTime: '19:20', justificationReason: '' }));
  });

  it('givenDirector_whenOpeningAClass_thenSeesTheTeacherAttendanceReadOnly', async () => {
    stubBook();
    server.use(myPermissionsHandler([READ, RECORD]), teacherAttendanceListHandler({ 1: [justified] }));
    renderBook('director');

    const sheet = await openClass('lun 14/12');
    expect(await within(sheet).findByText('Justificada')).toBeInTheDocument();
    expect(within(sheet).getByText('Motivo: Licencia por enfermedad.')).toBeInTheDocument();
    expect(within(sheet).getByText(/la asistencia del docente la carga Preceptoría/)).toBeInTheDocument();
    expect(within(sheet).getByText(/Si nadie dictó la clase, cancelala/)).toBeInTheDocument();
    expect(within(sheet).queryByRole('combobox')).not.toBeInTheDocument();
    expect(within(sheet).queryByRole('button', { name: 'Guardar asistencia' })).not.toBeInTheDocument();
  });

  it('givenTeacher_whenOpeningAClass_thenSeesOnlyTheirOwnAttendanceWithoutActions', async () => {
    stubBook();
    server.use(myPermissionsHandler([READ]), teacherAttendanceListHandler({ 1: [late] }));
    renderBook('docente');

    expect(await screen.findByText('Llegó 19:20')).toBeInTheDocument();
    const sheet = await openClass('lun 14/12');
    expect(await within(sheet).findByText('Tarde')).toBeInTheDocument();
    expect(within(sheet).getByText('19:20')).toBeInTheDocument();
    expect(within(sheet).queryByRole('button', { name: 'Guardar asistencia' })).not.toBeInTheDocument();
    expect(within(sheet).queryByText(/Si nadie dictó la clase/)).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Descargar' })).not.toBeInTheDocument();
  });

  it('givenCanceledClass_whenOpeningIt_thenHidesTheTeacherAttendanceBlock', async () => {
    stubBook();
    server.use(myPermissionsHandler([READ, RECORD]), teacherAttendanceListHandler());
    renderBook('preceptor');

    const sheet = await openClass('vie 18/12');
    expect(within(sheet).getByText('Clase cancelada')).toBeInTheDocument();
    expect(within(sheet).queryByText('Asistencia del docente')).not.toBeInTheDocument();
    expect(within(sheet).queryByRole('button', { name: 'Guardar asistencia' })).not.toBeInTheDocument();
  });

  it('givenForbiddenTeacherAttendance_whenOpeningAClass_thenShowsTheForbiddenState', async () => {
    stubBook();
    server.use(
      myPermissionsHandler([READ]),
      http.get(`${API}/class-sessions/:id/teacher-attendance`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })),
    );
    renderBook('director');

    expect((await screen.findAllByText('No disponible')).length).toBeGreaterThan(0);
    const sheet = await openClass('lun 14/12');
    expect(await within(sheet).findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
  });

  it('givenRoleWithoutTheReadPermission_whenListingTheBook_thenHidesTheTeacherAttendance', async () => {
    stubBook();
    server.use(myPermissionsHandler([]));
    renderBook('administrativo');

    expect(await screen.findByText('Límites laterales')).toBeInTheDocument();
    expect(screen.queryByRole('columnheader', { name: 'Asistencia docente' })).not.toBeInTheDocument();
    await openClass('lun 14/12');
    expect(screen.queryByText('Asistencia del docente')).not.toBeInTheDocument();
  });
});
