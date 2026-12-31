import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { BajasDeCurso } from '@/features/enrollment/pages/BajasDeCurso';

const API = 'http://localhost:8080';

const REQUEST = {
  id: 4,
  courseEnrollmentId: 7,
  courseId: 10,
  courseName: 'Fotografía digital',
  studentId: 3,
  studentName: 'Alumna Uno',
  status: 'PENDING',
  reason: 'Cambio de horario laboral',
  requestedAt: '2026-12-30T10:00:00',
  resolvedAt: null,
  rejectionReason: null,
  enrollmentDate: '2026-03-01T10:00:00',
  waitingCount: 5,
};

function givenPermissions(codes) {
  server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: codes })));
}

function givenPending(requests) {
  server.use(http.get(`${API}/course-withdrawal-requests`, () => HttpResponse.json(requests)));
}

describe('BajasDeCurso', () => {
  it('rejectsARequestOnlyWithAReason', async () => {
    const user = userEvent.setup();
    let body = null;
    givenPermissions(['enrollment.withdraw_enrollment']);
    givenPending([REQUEST]);
    server.use(
      http.post(`${API}/course-withdrawal-requests/4/reject`, async ({ request }) => {
        body = await request.json();
        return new HttpResponse(null, { status: 204 });
      }),
    );
    renderWithProviders(<BajasDeCurso />);

    await user.click((await screen.findAllByRole('button', { name: 'Rechazar el pedido de Alumna Uno' }))[0]);
    const dialog = screen.getByRole('dialog');
    expect(within(dialog).getByRole('button', { name: 'Rechazar pedido' })).toBeDisabled();
    await user.type(within(dialog).getByLabelText('Motivo para el alumno (obligatorio)'), 'Pasá por administración');
    await user.click(within(dialog).getByRole('button', { name: 'Rechazar pedido' }));

    await waitFor(() => expect(body).toEqual({ reason: 'Pasá por administración' }));
  });

  it('confirmsThroughTheWithdrawalDialogWithTheStudentReason', async () => {
    const user = userEvent.setup();
    let body = null;
    givenPermissions(['enrollment.withdraw_enrollment']);
    givenPending([REQUEST]);
    server.use(
      http.post(`${API}/course-withdrawal-requests/4/confirm`, async ({ request }) => {
        body = await request.json();
        return new HttpResponse(null, { status: 204 });
      }),
    );
    renderWithProviders(<BajasDeCurso />);

    await user.click((await screen.findAllByRole('button', { name: 'Confirmar la baja de Alumna Uno' }))[0]);
    const dialog = screen.getByRole('dialog');
    expect(within(dialog).getByText('Se libera un lugar: hay 5 personas en lista de espera.')).toBeInTheDocument();
    expect(within(dialog).queryByLabelText(/Fecha de la baja/)).not.toBeInTheDocument();
    await user.type(within(dialog).getByLabelText('Escribí BAJA para confirmar'), 'BAJA');
    await user.click(within(dialog).getByRole('button', { name: 'Dar de baja del curso' }));

    await waitFor(() => expect(body).toEqual({ reason: 'Cambio de horario laboral' }));
  });

  it('hidesTheDecisionButtonsWithoutThePermission', async () => {
    givenPermissions([]);
    givenPending([REQUEST]);
    renderWithProviders(<BajasDeCurso />);

    expect((await screen.findAllByText('Alumna Uno')).length).toBeGreaterThan(0);
    expect(screen.queryByRole('button', { name: 'Confirmar la baja de Alumna Uno' })).not.toBeInTheDocument();
    expect(screen.getByText(/requiere el permiso de dar de baja inscripciones/)).toBeInTheDocument();
  });

  it('showsAnEmptyStateWithoutRequests', async () => {
    givenPending([]);
    renderWithProviders(<BajasDeCurso />);

    expect(await screen.findByText('No hay pedidos de baja')).toBeInTheDocument();
  });
});
