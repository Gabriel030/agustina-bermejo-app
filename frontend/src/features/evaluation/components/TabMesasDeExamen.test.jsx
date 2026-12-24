import { describe, expect, it } from 'vitest';
import { errorBody } from '@/test/fixtures/errors';
import { examBoardFixture } from '@/test/fixtures/examBoards';
import { contractObject } from '@/test/fixtures/fromContract';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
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

  it('given the registration is blocked by debt, when the student tries to sign up, then the llamado is disabled with the reason and the request notice shows', async () => {
    server.use(
      http.get(`${API}/me/exam-boards`, () => HttpResponse.json([examBoardFixture()])),
      http.post(`${API}/me/exam-board-registrations`, () =>
        HttpResponse.json(errorBody('FINAL_EXAM_REGISTRATION_BLOCKED_BY_DEBT'), { status: 409 }),
      ),
    );
    const user = userEvent.setup();
    renderWithProviders(<LlamadosDisponibles subjectId={3} programSectionEnrollmentId={9} misInscripciones={[]} />);

    await user.click(await screen.findByRole('button', { name: 'Inscribirme a este llamado' }));

    expect(await screen.findByText('No podés anotarte: tenés cuotas vencidas por encima de lo permitido.')).toBeInTheDocument();
    expect(screen.getByText('Tenés cuotas vencidas por encima de lo permitido.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Inscribirme a este llamado' })).toBeDisabled();
  });

  it('given the habilitación is approved for the exam period, when the llamados render, then the sign-up stays enabled', async () => {
    server.use(
      http.get(`${API}/me/exam-boards`, () => HttpResponse.json([examBoardFixture()])),
      http.get(`${API}/me/debt-block-exception-requests`, () =>
        HttpResponse.json(
          contractObject('/me/debt-block-exception-requests', {
            status: 'APPROVED',
            expiresAt: '2027-02-28T23:59:59Z',
            requestedAt: '2026-12-23T10:00:00Z',
            decisionReason: null,
          }),
        ),
      ),
    );
    renderWithProviders(<LlamadosDisponibles subjectId={3} programSectionEnrollmentId={9} misInscripciones={[]} />);

    expect(await screen.findByText('Habilitada hasta el 28/02/2027.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Inscribirme a este llamado' })).toBeEnabled();
  });

  it('given the habilitación is pending for the exam period, when the llamados render, then the sign-up is disabled with the pending reason', async () => {
    server.use(
      http.get(`${API}/me/exam-boards`, () => HttpResponse.json([examBoardFixture()])),
      http.get(`${API}/me/debt-block-exception-requests`, () =>
        HttpResponse.json(contractObject('/me/debt-block-exception-requests', { status: 'PENDING', requestedAt: '2026-12-23T10:00:00Z', expiresAt: null, decisionReason: null })),
      ),
    );
    renderWithProviders(<LlamadosDisponibles subjectId={3} programSectionEnrollmentId={9} misInscripciones={[]} />);

    expect(await screen.findByText('Tu pedido de habilitación está pendiente de Dirección.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Inscribirme a este llamado' })).toBeDisabled();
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
