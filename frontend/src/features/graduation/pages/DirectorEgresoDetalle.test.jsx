import { beforeEach, describe, expect, it } from 'vitest';
import { errorBody } from '@/test/fixtures/errors';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { Toaster } from '@/components/ui/toaster';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { DirectorEgresoDetalle } from '@/features/graduation/pages/DirectorEgresoDetalle';
import { writeTabRole } from '@/lib/activeRole';

beforeEach(() => writeTabRole('DIRECTOR'));

const API = 'http://localhost:8080';

function graduation(overrides = {}) {
  return {
    id: 3,
    programEnrollmentId: 2,
    studentId: 7,
    studentName: 'Martina Acosta',
    programName: 'Profesorado de Educación Inicial',
    status: 'ADMIN_VERIFIED',
    requestedAt: '2026-09-20T10:00:00',
    decidedAt: null,
    rejectionReason: null,
    ...overrides,
  };
}

function progress(overrides = {}) {
  return {
    creditosAcumulados: 144,
    usesCredits: true,
    creditosRequeridos: 144,
    promedioGeneral: 7.5,
    obligatoriasPendientes: [],
    elegibleParaCompletar: true,
    ...overrides,
  };
}

function mockGraduation({ graduationBody = () => graduation(), progressBody = progress(), approve } = {}) {
  server.use(
    http.get(`${API}/graduation-requests/3`, () => HttpResponse.json(graduationBody())),
    http.get(`${API}/program-enrollments/2/progress`, () => HttpResponse.json(progressBody)),
    http.get(`${API}/program-enrollments/2/attendance-summary`, () => HttpResponse.json([])),
    http.get(`${API}/students/7/billing-overview`, () => HttpResponse.json([{ paymentStatus: 'UP_TO_DATE' }])),
    http.post(`${API}/graduation-requests/3/approve`, approve ?? (() => HttpResponse.json(graduation({ status: 'APPROVED' })))),
  );
}

function renderDetail(id = '3') {
  return renderWithProviders(
    <>
      <Routes>
        <Route path="/aprobaciones/egresos/:id" element={<DirectorEgresoDetalle />} />
        <Route path="/aprobaciones/egresos" element={<div>Bandeja de egresos</div>} />
      </Routes>
      <Toaster />
    </>,
    { route: `/aprobaciones/egresos/${id}` },
  );
}

describe('DirectorEgresoDetalle', () => {
  it('shows a not found state instead of an endless skeleton when the graduation request does not exist', async () => {
    server.use(http.get(`${API}/graduation-requests/99999`, () => new HttpResponse(null, { status: 404 })));

    renderDetail('99999');

    expect(await screen.findByText('Este trámite no existe o ya no está disponible')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Volver a Egresos' })).toBeInTheDocument();
  });

  it('doesNotOfferApprovingOrRejectingWhileWaitingForDebtVerification', async () => {
    mockGraduation({ graduationBody: () => graduation({ status: 'REQUESTED' }) });

    renderDetail();

    expect(await screen.findAllByText('Esperando verificación de deuda')).not.toHaveLength(0);
    expect(screen.getByText(/todavía tiene que verificar la deuda del alumno/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Aprobar egreso' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Rechazar' })).not.toBeInTheDocument();
  });

  it('lists which mandatory subjects are still missing', async () => {
    mockGraduation({
      progressBody: progress({
        creditosAcumulados: 72,
        obligatoriasPendientes: ['Práctica Docente IV', 'Didáctica de la Matemática'],
        elegibleParaCompletar: false,
      }),
    });

    renderDetail();

    expect(await screen.findByText('Práctica Docente IV')).toBeInTheDocument();
    expect(screen.getByText('Didáctica de la Matemática')).toBeInTheDocument();
  });

  it('does not offer approving a student who does not meet the graduation requirements', async () => {
    mockGraduation({ progressBody: progress({ obligatoriasPendientes: ['Práctica Docente IV'], elegibleParaCompletar: false }) });

    renderDetail();

    expect(await screen.findByText('Práctica Docente IV')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Aprobar egreso' })).toBeDisabled();
    expect(screen.getByText(/todavía no cumple los requisitos del plan/)).toBeInTheDocument();
  });

  it('warns and refreshes when another director account already decided the graduation', async () => {
    let decided = false;
    mockGraduation({
      graduationBody: () => (decided ? graduation({ status: 'REJECTED', rejectionReason: 'Adeuda materias', decidedAt: '2026-10-01T10:00:00' }) : graduation()),
      approve: () => {
        decided = true;
        return HttpResponse.json(errorBody('INVALID_GRADUATION_REQUEST_STATE'), { status: 409 });
      },
    });
    const user = userEvent.setup();
    renderDetail();

    const approveButton = await screen.findByRole('button', { name: 'Aprobar egreso' });
    await waitFor(() => expect(approveButton).toBeEnabled());
    await user.click(approveButton);
    await user.click(await screen.findByRole('button', { name: 'Aprobar' }));

    expect((await screen.findAllByText('Otra persona de dirección ya decidió este trámite.')).length).toBeGreaterThan(0);
    expect(await screen.findByText('Rechazado')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Aprobar egreso' })).not.toBeInTheDocument();
  });

  it('explains that the program enrollment is no longer active when the backend blocks the approval', async () => {
    mockGraduation({ approve: () => HttpResponse.json(errorBody('PROGRAM_ENROLLMENT_REQUIRED'), { status: 400 }) });
    const user = userEvent.setup();
    renderDetail();

    const approveButton = await screen.findByRole('button', { name: 'Aprobar egreso' });
    await waitFor(() => expect(approveButton).toBeEnabled());
    await user.click(approveButton);
    await user.click(await screen.findByRole('button', { name: 'Aprobar' }));

    expect((await screen.findAllByText('No se puede aprobar: la matrícula del alumno ya no está activa.')).length).toBeGreaterThan(0);
  });

  it('explains that the student has unpaid installments when the backend blocks the approval', async () => {
    mockGraduation({ approve: () => HttpResponse.json(errorBody('PENDING_DEBT'), { status: 409 }) });
    const user = userEvent.setup();
    renderDetail();

    const approveButton = await screen.findByRole('button', { name: 'Aprobar egreso' });
    await waitFor(() => expect(approveButton).toBeEnabled());
    await user.click(approveButton);
    await user.click(await screen.findByRole('button', { name: 'Aprobar' }));

    expect((await screen.findAllByText('No se puede aprobar: el alumno tiene cuotas impagas.')).length).toBeGreaterThan(0);
  });

  it('approves the graduation after confirming the summary dialog', async () => {
    mockGraduation();
    const user = userEvent.setup();
    renderDetail();

    const approveButton = await screen.findByRole('button', { name: 'Aprobar egreso' });
    await waitFor(() => expect(approveButton).toBeEnabled());
    await user.click(approveButton);
    expect(await screen.findByText('Aprobar egreso', { selector: '[data-slot="dialog-title"]' })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Aprobar' }));

    expect(await screen.findByText('Bandeja de egresos')).toBeInTheDocument();
  });

  it('requires a rejection reason of at least 10 characters', async () => {
    mockGraduation();
    const user = userEvent.setup();
    renderDetail();

    await user.click(await screen.findByRole('button', { name: 'Rechazar' }));
    expect(await screen.findByText('Rechazar egreso')).toBeInTheDocument();
    await user.type(screen.getByPlaceholderText('Motivo del rechazo'), 'corto');
    await user.click(screen.getAllByRole('button', { name: 'Rechazar' }).at(-1));

    expect(await screen.findByRole('alert')).toHaveTextContent('al menos 10 caracteres');
  });

  it('blocks the approval and shows the error when the requirements check fails', async () => {
    mockGraduation();
    server.use(http.get(`${API}/program-enrollments/2/progress`, () => HttpResponse.json(errorBody('X'), { status: 500 })));
    renderDetail();

    expect(await screen.findByText(/No pudimos verificar los requisitos/)).toBeInTheDocument();
    await waitFor(() => expect(screen.getByRole('button', { name: 'Aprobar egreso' })).toBeDisabled());
  });
});
