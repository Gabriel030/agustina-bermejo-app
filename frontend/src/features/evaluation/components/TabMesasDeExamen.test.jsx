import { describe, expect, it } from 'vitest';
import { errorBody } from '@/test/fixtures/errors';
import { contractObject } from '@/test/fixtures/fromContract';
import { examBoardFixture } from '@/test/fixtures/examBoards';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import {
  blockedByDebtEligibility,
  examBoardRegistrationEligibility,
  examBoardRegistrationEligibilityHandler,
} from '@/test/mocks/examBoardRegistrationEligibilityHandlers';
import { renderWithProviders } from '@/test/renderWithProviders';
import { TabMesasDeExamen, LlamadosDisponibles } from '@/features/evaluation/components/TabMesasDeExamen';

const API = 'http://localhost:8080';

describe('LlamadosDisponibles', () => {
  it('explica que las inasistencias bloquean el final en vez de un error genérico', async () => {
    server.use(
      http.get(`${API}/me/exam-boards`, () => HttpResponse.json([examBoardFixture()])),
      http.post(`${API}/me/exam-board-registrations`, () =>
        HttpResponse.json(errorBody('STUDENT_FREE_BY_ABSENCES'), { status: 409 }),
      ),
    );
    const user = userEvent.setup();
    renderWithProviders(<LlamadosDisponibles subjectId={3} programSectionEnrollmentId={9} misInscripciones={[]} />);

    await user.click(await screen.findByRole('button', { name: 'Inscribirme a este llamado' }));

    expect(
      await screen.findByText('Superaste el máximo de inasistencias: justificalas para poder inscribirte al final.'),
    ).toBeInTheDocument();
  });

  it('ante otro error muestra el mensaje genérico', async () => {
    server.use(
      http.get(`${API}/me/exam-boards`, () => HttpResponse.json([examBoardFixture()])),
      http.post(`${API}/me/exam-board-registrations`, () => new HttpResponse(null, { status: 500 })),
    );
    const user = userEvent.setup();
    renderWithProviders(<LlamadosDisponibles subjectId={3} programSectionEnrollmentId={9} misInscripciones={[]} />);

    await user.click(await screen.findByRole('button', { name: 'Inscribirme a este llamado' }));

    expect(await screen.findByText('No pudimos inscribirte, probá de nuevo.')).toBeInTheDocument();
  });

  it('disables the sign-up button with the reason when the student is free by absences', async () => {
    server.use(http.get(`${API}/me/exam-boards`, () => HttpResponse.json([examBoardFixture()])));
    renderWithProviders(
      <LlamadosDisponibles
        subjectId={3}
        programSectionEnrollmentId={9}
        misInscripciones={[]}
        eligibility={{ eligible: false, reason: 'FREE_BY_ABSENCES' }}
      />,
    );

    expect(await screen.findByRole('button', { name: 'Inscribirme a este llamado' })).toBeDisabled();
    expect(screen.getByText('Libre por inasistencias: justificalas para poder inscribirte al final.')).toBeInTheDocument();
  });

  it('disables the sign-up button with the reason when the coursework is not regular', async () => {
    server.use(http.get(`${API}/me/exam-boards`, () => HttpResponse.json([examBoardFixture()])));
    renderWithProviders(
      <LlamadosDisponibles
        subjectId={3}
        programSectionEnrollmentId={9}
        misInscripciones={[]}
        eligibility={{ eligible: false, reason: 'COURSEWORK_NOT_REGULAR' }}
      />,
    );

    expect(await screen.findByRole('button', { name: 'Inscribirme a este llamado' })).toBeDisabled();
    expect(screen.getByText('Necesitás la cursada regular de la materia para rendir el final.')).toBeInTheDocument();
  });

  it('keeps the sign-up button enabled when the student is eligible', async () => {
    server.use(http.get(`${API}/me/exam-boards`, () => HttpResponse.json([examBoardFixture()])));
    renderWithProviders(
      <LlamadosDisponibles
        subjectId={3}
        programSectionEnrollmentId={9}
        misInscripciones={[]}
        eligibility={{ eligible: true, reason: null }}
      />,
    );

    expect(await screen.findByRole('button', { name: 'Inscribirme a este llamado' })).toBeEnabled();
  });

  it('given the board is full, when the llamados render, then Sin cupo shows and sign-up is disabled', async () => {
    server.use(http.get(`${API}/me/exam-boards`, () => HttpResponse.json([examBoardFixture({ capacity: 2, registeredCount: 2 })])));
    renderWithProviders(
      <LlamadosDisponibles
        subjectId={3}
        programSectionEnrollmentId={9}
        misInscripciones={[]}
        eligibility={{ eligible: true, reason: null }}
      />,
    );

    expect(await screen.findByText('Sin cupo')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Inscribirme a este llamado' })).toBeDisabled();
  });

  it('given the board has seats left, when the llamados render, then no Sin cupo shows and sign-up is enabled', async () => {
    server.use(http.get(`${API}/me/exam-boards`, () => HttpResponse.json([examBoardFixture({ capacity: 2, registeredCount: 1 })])));
    renderWithProviders(
      <LlamadosDisponibles
        subjectId={3}
        programSectionEnrollmentId={9}
        misInscripciones={[]}
        eligibility={{ eligible: true, reason: null }}
      />,
    );

    expect(await screen.findByRole('button', { name: 'Inscribirme a este llamado' })).toBeEnabled();
    expect(screen.queryByText('Sin cupo')).not.toBeInTheDocument();
  });
});

describe('TabMesasDeExamen', () => {
  it('distingue una mesa cancelada de una inscripción dada de baja', async () => {
    const mesa = {
      subjectName: 'Didáctica',
      examDate: '2026-12-01T09:00:00',
      classroom: 'Aula 1',
      registeredCount: null,
      subjectId: 3,
      courseSubjectId: 4,
      courseSubjectName: 'Didáctica',
      termId: 1,
      registrationStart: '2026-11-01T09:00:00',
      registrationEnd: '2026-11-20T09:00:00',
      tribunal: [],
      tribunalInstructorIds: [],
      canceledAt: null,
      cancelReason: null,
      rescheduledFrom: null,
    };
    server.use(
      http.get(`${API}/me/program-section-enrollments`, () => HttpResponse.json([])),
      http.get(`${API}/me/exam-board-registrations`, () =>
        HttpResponse.json([
          { id: 1, enrollmentId: 9, status: 'WITHDRAWN', score: 0, examBoard: { ...mesa, id: 10, status: 'CANCELED', cancelReason: 'Paro docente' } },
          { id: 2, enrollmentId: 9, status: 'WITHDRAWN', score: 0, examBoard: { ...mesa, id: 11, status: 'SCHEDULED' } },
          { id: 3, enrollmentId: 9, status: 'ABSENT', score: 0, examBoard: { ...mesa, id: 12, status: 'CLOSED' } },
        ]),
      ),
    );
    const user = userEvent.setup();
    renderWithProviders(<TabMesasDeExamen />);

    await user.click(await screen.findByRole('tab', { name: 'Mis inscripciones' }));

    expect(await screen.findByText('Mesa cancelada')).toBeInTheDocument();
    expect(screen.getByText('Motivo: Paro docente')).toBeInTheDocument();
    expect(screen.getByText('De baja')).toBeInTheDocument();
    expect(screen.getByText('Ausente')).toBeInTheDocument();
  });
});

describe('LlamadosDisponibles debt notice', () => {
  const renderCalls = () => {
    server.use(http.get(`${API}/me/exam-boards`, () => HttpResponse.json([examBoardFixture()])));
    renderWithProviders(<LlamadosDisponibles subjectId={3} programSectionEnrollmentId={9} misInscripciones={[]} />);
  };

  it('blocks the sign-up and shows the overdue count and amount when the student is blocked by debt', async () => {
    server.use(examBoardRegistrationEligibilityHandler(() => HttpResponse.json(blockedByDebtEligibility({ overdueDocuments: 3, overdueAmount: { amount: '142500.00', currency: 'ARS' } }))));
    renderCalls();

    expect(await screen.findByText('No podés inscribirte: tenés 3 comprobantes vencidos')).toBeInTheDocument();
    expect(screen.getByText('$ 142.500')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Ir a Pagos' })).toHaveAttribute('href', '/alumno/pagos');
    expect(screen.getByRole('button', { name: 'Inscribirme a este llamado' })).toBeDisabled();
    expect(screen.getByText('Bloqueado por deuda')).toBeInTheDocument();
  });

  it('explains that a payment under review unblocks once approved', async () => {
    server.use(examBoardRegistrationEligibilityHandler(() => HttpResponse.json(blockedByDebtEligibility({ paymentUnderReview: true }))));
    renderCalls();

    expect(await screen.findByText('Tu pago está en revisión: se destraba cuando se apruebe')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Inscribirme a este llamado' })).toBeDisabled();
    expect(screen.getByText('Pago en revisión')).toBeInTheDocument();
  });

  it('shows the active exception expiry and keeps the sign-up enabled', async () => {
    server.use(examBoardRegistrationEligibilityHandler(() => HttpResponse.json(examBoardRegistrationEligibility({ exceptionExpiresAt: '2027-03-15T23:59:59Z' }))));
    renderCalls();

    expect(await screen.findByText('Vence el 15 de marzo de 2027.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Inscribirme a este llamado' })).toBeEnabled();
  });

  it('shows no notice when the student has no debt', async () => {
    renderCalls();

    expect(await screen.findByRole('button', { name: 'Inscribirme a este llamado' })).toBeEnabled();
    expect(screen.queryByText(/No podés inscribirte/)).not.toBeInTheDocument();
  });

  it('keeps the sign-up enabled and offers a retry when the debt check fails', async () => {
    server.use(examBoardRegistrationEligibilityHandler(() => new HttpResponse(null, { status: 500 })));
    renderCalls();

    expect(await screen.findByText('No pudimos revisar tu deuda')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Inscribirme a este llamado' })).toBeEnabled();
  });
});

describe('LlamadosDisponibles debt habilitación', () => {
  const REQUEST_PATH = '/me/debt-block-exception-requests';
  const BLOCKED_NOTICE_TEXT = 'No podés anotarte: tenés cuotas vencidas por encima de lo permitido.';
  const PERIOD_TERM_ID = 1;

  function renderLlamados() {
    server.use(http.get(`${API}/me/exam-boards`, () => HttpResponse.json([examBoardFixture()])));
    renderWithProviders(<LlamadosDisponibles subjectId={3} programSectionEnrollmentId={9} misInscripciones={[]} />);
  }

  function requestState(overrides) {
    server.use(http.get(`${API}${REQUEST_PATH}`, () => HttpResponse.json(contractObject(REQUEST_PATH, overrides))));
  }

  it('given the student is blocked by debt without a request, when the llamados render, then only the request button shows and the registration notice is not duplicated', async () => {
    server.use(examBoardRegistrationEligibilityHandler(() => HttpResponse.json(blockedByDebtEligibility())));
    requestState({ status: 'NONE', requestedAt: null, expiresAt: null, decisionReason: null });
    renderLlamados();

    expect(await screen.findByRole('button', { name: 'Pedir habilitación' })).toBeInTheDocument();
    expect(screen.getByText('No podés inscribirte: tenés 2 comprobantes vencidos')).toBeInTheDocument();
    expect(screen.queryByText(BLOCKED_NOTICE_TEXT)).not.toBeInTheDocument();
  });

  it('given the student is blocked by debt, when they send the reason, then the pending line replaces the request button', async () => {
    let currentState = { status: 'NONE', requestedAt: null, expiresAt: null, decisionReason: null };
    let sentBody = null;
    server.use(
      examBoardRegistrationEligibilityHandler(() => HttpResponse.json(blockedByDebtEligibility())),
      http.get(`${API}${REQUEST_PATH}`, () => HttpResponse.json(contractObject(REQUEST_PATH, currentState))),
      http.post(`${API}${REQUEST_PATH}`, async ({ request }) => {
        sentBody = await request.json();
        currentState = { ...currentState, status: 'PENDING', requestedAt: '2026-12-23T10:00:00Z' };
        return HttpResponse.json({ authorizationRequestId: 5 }, { status: 202 });
      }),
    );
    renderLlamados();
    const user = userEvent.setup();
    await user.click(await screen.findByRole('button', { name: 'Pedir habilitación' }));
    const dialog = await screen.findByRole('dialog');
    await user.type(within(dialog).getByRole('textbox', { name: 'Motivo' }), 'Cobro el sueldo el 5 de enero.');
    await user.click(within(dialog).getByRole('button', { name: 'Enviar pedido' }));

    expect(await screen.findByText('Tu pedido de habilitación está pendiente.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Pedir habilitación' })).not.toBeInTheDocument();
    expect(sentBody).toEqual({ context: 'FINAL_EXAM', termId: PERIOD_TERM_ID, reason: 'Cobro el sueldo el 5 de enero.' });
  });

  it('given the habilitación is pending, when the llamados render, then the pending line shows and no request is offered', async () => {
    server.use(examBoardRegistrationEligibilityHandler(() => HttpResponse.json(blockedByDebtEligibility())));
    requestState({ status: 'PENDING', requestedAt: '2026-12-23T10:00:00Z', expiresAt: null, decisionReason: null });
    renderLlamados();

    expect(await screen.findByText('Tu pedido de habilitación está pendiente.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Pedir habilitación' })).not.toBeInTheDocument();
  });

  it('given the habilitación was rejected, when the llamados render, then the director reason shows and asking again is offered', async () => {
    server.use(examBoardRegistrationEligibilityHandler(() => HttpResponse.json(blockedByDebtEligibility())));
    requestState({ status: 'REJECTED', decisionReason: 'Regularizá la cuota de noviembre.', requestedAt: '2026-12-23T10:00:00Z', expiresAt: null });
    renderLlamados();

    expect(await screen.findByText('Motivo: «Regularizá la cuota de noviembre.»')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Pedir de nuevo' })).toBeInTheDocument();
  });

  it('given the habilitación is approved, when the llamados render, then only develop exception notice shows and the sign-up is enabled', async () => {
    server.use(
      examBoardRegistrationEligibilityHandler(() => HttpResponse.json(examBoardRegistrationEligibility({ exceptionExpiresAt: '2027-03-15T23:59:59Z' }))),
    );
    requestState({ status: 'APPROVED', expiresAt: '2027-02-28T23:59:59Z', requestedAt: '2026-12-23T10:00:00Z', decisionReason: null });
    renderLlamados();

    expect(await screen.findByText('Tenés una excepción para inscribirte en este período')).toBeInTheDocument();
    expect(screen.queryByText(/Habilitada hasta/)).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Inscribirme a este llamado' })).toBeEnabled();
  });

  it('given the payment is under review, when the llamados render, then no request button is offered', async () => {
    server.use(examBoardRegistrationEligibilityHandler(() => HttpResponse.json(blockedByDebtEligibility({ paymentUnderReview: true }))));
    requestState({ status: 'NONE', requestedAt: null, expiresAt: null, decisionReason: null });
    renderLlamados();

    expect(await screen.findByText('Tu pago está en revisión: se destraba cuando se apruebe')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Pedir habilitación' })).not.toBeInTheDocument();
  });
});

describe('LlamadosDisponibles exam right', () => {
  function withExamRight(examRight) {
    server.use(
      http.get(`${API}/me/exam-boards`, () => HttpResponse.json([examBoardFixture()])),
      examBoardRegistrationEligibilityHandler(() => HttpResponse.json(examBoardRegistrationEligibility({ examRight }))),
    );
    renderWithProviders(<LlamadosDisponibles subjectId={3} programSectionEnrollmentId={9} misInscripciones={[]} />);
  }

  it('tells until when the registration is free', async () => {
    withExamRight({ status: 'FREE', freeUntil: '2027-03-31', amount: null, blockedByOverdueDebt: false });

    expect(await screen.findByText(/si te inscribís hasta el 31\/03\/2027/)).toBeInTheDocument();
  });

  it('asks for confirmation before issuing a charge', async () => {
    let posted = false;
    server.use(
      http.post(`${API}/me/exam-board-registrations`, () => {
        posted = true;
        return new HttpResponse(null, { status: 500 });
      }),
    );
    withExamRight({ status: 'ALWAYS_CHARGED', freeUntil: null, amount: { amount: '15000.00', currency: 'ARS' }, blockedByOverdueDebt: false });
    const user = userEvent.setup();
    await screen.findByText(/Derecho de examen:/);

    await user.click(screen.getByRole('button', { name: 'Inscribirme a este llamado' }));

    expect(posted).toBe(false);
    await user.click(screen.getByRole('button', { name: 'Inscribirme' }));
    await screen.findByText('No pudimos inscribirte, probá de nuevo.');
    expect(posted).toBe(true);
  });

  it('disables the sign-up when the charge has no price', async () => {
    withExamRight({ status: 'PERIOD_EXPIRED', freeUntil: '2026-01-31', amount: null, blockedByOverdueDebt: false });

    expect(await screen.findByText('Falta el precio')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Inscribirme a este llamado' })).toBeDisabled();
  });
});
