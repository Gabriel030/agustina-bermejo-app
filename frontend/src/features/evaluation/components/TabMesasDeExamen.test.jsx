import { describe, expect, it } from 'vitest';
import { errorBody } from '@/test/fixtures/errors';
import { examBoardFixture } from '@/test/fixtures/examBoards';
import { screen } from '@testing-library/react';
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
