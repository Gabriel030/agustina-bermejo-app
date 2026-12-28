import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { contractObject } from '@/test/fixtures/fromContract';
import { InscripcionMaterias } from './InscripcionMaterias';

const API = 'http://localhost:8080';

const PROGRAM_ENROLLMENT = {
  id: 7,
  studentId: 3,
  programId: 11,
  programName: 'Tecnicatura en Cerámica',
  status: 'ACTIVE',
  enrollmentDate: '2027-03-01T10:00:00Z',
  completionDate: '2030-12-01T10:00:00Z',
};

const PROGRAM_SUBJECT = {
  id: 501,
  programId: 11,
  subjectId: 81,
  subjectCode: 'CER-101',
  subjectName: 'Modelado I',
  curricularYear: 1,
  curricularTerm: 1,
  credits: 6,
  category: 'REQUIRED',
  status: 'ACTIVE',
  subjectStatus: 'ACTIVE',
  sortOrder: 1,
  weeklyHours: 4,
  weeklyHoursLab: 0,
  electiveGroupId: null,
};

const SECTION = {
  id: 900,
  subjectId: 81,
  subjectName: 'Modelado I',
  name: 'Comisión A',
  code: 'MOD-A',
  description: '',
  shift: 'MORNING',
  termId: 4,
  capacity: 30,
  schedule: 'Lunes 18 a 21',
  slots: [],
  maxAbsencePercent: 25,
  status: 'ACTIVE',
};

const slot = (dayOfWeek, startTime, endTime) => ({ dayOfWeek, startTime, endTime, classroomName: 'Aula 3' });

const SECTION_B = { ...SECTION, id: 901, name: 'Comisión B', code: 'MOD-B' };

const ENROLLED_CHEMISTRY = {
  id: 77,
  programEnrollmentId: 7,
  sectionId: 950,
  subjectId: 82,
  subjectName: 'Química General',
  subjectCode: 'QUI-101',
  sectionName: 'Comisión Q',
  curricularYear: 1,
  curricularTerm: 'FIRST',
  attemptNumber: 1,
  status: 'ENROLLED',
  finalScore: 0,
  finalGradeType: 'FINAL_EXAM',
  instructorTitular: 'Marcos Peña',
  instructorAdjunto: 'Sin adjunto',
  schedule: 'Martes 18:00-20:00',
  slots: [slot('TUESDAY', '18:00:00', '20:00:00')],
  droppedAt: '2026-12-01T10:00:00',
  enrolledAt: '2026-03-01T10:00:00',
};

function useStudentWithOpenSection(sections = [SECTION], enrollments = []) {
  server.use(
    http.get(`${API}/me/program-enrollments`, () => HttpResponse.json([PROGRAM_ENROLLMENT])),
    http.get(`${API}/me/section-enrollments`, () => HttpResponse.json(enrollments)),
    http.get(`${API}/programs/:id/subjects`, () => HttpResponse.json([PROGRAM_SUBJECT])),
    http.get(`${API}/subjects/:id/sections`, ({ params }) =>
      HttpResponse.json(params.id === '81' ? sections : []),
    ),
    http.get(`${API}/me/program-enrollments/:id/enrollment-fee-status`, () => HttpResponse.json([])),
  );
}

describe('InscripcionMaterias', () => {
  it('lists the open sections of the chosen plan subject', async () => {
    useStudentWithOpenSection();
    renderWithProviders(<InscripcionMaterias carreraId={7} onCerrar={() => {}} />);

    await userEvent.setup().click(await screen.findByRole('button', { name: /Modelado I/ }));

    expect(await screen.findByRole('button', { name: /Comisión A/ })).toBeInTheDocument();
    expect(screen.queryByText('No hay comisiones abiertas')).not.toBeInTheDocument();
  });

  it('shows the unpaid fee notice without the pay button when billing is off', async () => {
    useStudentWithOpenSection();
    server.use(
      http.get(`${API}/me/modules`, () => HttpResponse.json({ billing: { mode: 'OFF' }, fiscalInvoicing: { enabled: false }, analytics: { enabled: false }, paymentMethods: [], billingNotifications: { enabled: false }, externalBilling: { enabled: false }, crm: { enabled: true }, chat: { enabled: true } })),
      http.get(`${API}/me/program-enrollments/:id/enrollment-fee-status`, () =>
        HttpResponse.json([{ templateId: 1, periodFrom: '2026-03-01', periodTo: '2026-12-01', satisfied: false, slot: 1, slotCount: 1, status: 'PENDING', invoiceId: 55, remainingBalance: { amount: '1000.00', currency: 'ARS' }, dueDate: '2026-12-01' }]),
      ),
    );
    renderWithProviders(<InscripcionMaterias carreraId={7} onCerrar={() => {}} />);
    await userEvent.setup().click(await screen.findByRole('button', { name: /Modelado I/ }));

    expect(await screen.findByText(/Para inscribirte tenés que pagar la matrícula/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Pagar matrícula' })).not.toBeInTheDocument();
  });

  it('shows the pay button for an unpaid fee when billing is on', async () => {
    useStudentWithOpenSection();
    server.use(
      http.get(`${API}/me/program-enrollments/:id/enrollment-fee-status`, () =>
        HttpResponse.json([{ templateId: 1, periodFrom: '2026-03-01', periodTo: '2026-12-01', satisfied: false, slot: 1, slotCount: 1, status: 'PENDING', invoiceId: 55, remainingBalance: { amount: '1000.00', currency: 'ARS' }, dueDate: '2026-12-01' }]),
      ),
    );
    renderWithProviders(<InscripcionMaterias carreraId={7} onCerrar={() => {}} />);
    await userEvent.setup().click(await screen.findByRole('button', { name: /Modelado I/ }));

    expect(await screen.findByRole('button', { name: 'Pagar matrícula' })).toBeInTheDocument();
  });

  it('shows the real weekly slots of each section', async () => {
    useStudentWithOpenSection([
      { ...SECTION, slots: [slot('THURSDAY', '18:00:00', '20:00:00'), slot('TUESDAY', '18:00:00', '20:00:00')] },
    ]);
    renderWithProviders(<InscripcionMaterias carreraId={7} onCerrar={() => {}} />);
    await userEvent.setup().click(await screen.findByRole('button', { name: /Modelado I/ }));

    expect(await screen.findByRole('button', { name: /Comisión A.*Martes 18:00–20:00 · Jueves 18:00–20:00/ })).toBeInTheDocument();
  });

  it('shows Horario a confirmar and keeps the section selectable when it has no slots', async () => {
    useStudentWithOpenSection([SECTION]);
    renderWithProviders(<InscripcionMaterias carreraId={7} onCerrar={() => {}} />);
    await userEvent.setup().click(await screen.findByRole('button', { name: /Modelado I/ }));

    const section = await screen.findByRole('button', { name: /Comisión A.*Horario a confirmar/ });
    expect(section).toBeEnabled();
    expect(screen.queryByText(/Se pisa con/)).not.toBeInTheDocument();
  });

  it('blocks a section that overlaps an enrolled section and names the subject it clashes with', async () => {
    useStudentWithOpenSection([{ ...SECTION, slots: [slot('TUESDAY', '19:00:00', '21:00:00')] }], [ENROLLED_CHEMISTRY]);
    renderWithProviders(<InscripcionMaterias carreraId={7} onCerrar={() => {}} />);
    await userEvent.setup().click(await screen.findByRole('button', { name: /Modelado I/ }));

    const section = await screen.findByRole('button', { name: /Comisión A/ });
    expect(section).toBeDisabled();
    expect(section).toHaveTextContent('Se pisa con Química General (Comisión Q, Martes 18:00–20:00)');
  });

  it('keeps a section selectable when it starts exactly when the enrolled section ends', async () => {
    useStudentWithOpenSection([{ ...SECTION, slots: [slot('TUESDAY', '20:00:00', '22:00:00')] }], [ENROLLED_CHEMISTRY]);
    renderWithProviders(<InscripcionMaterias carreraId={7} onCerrar={() => {}} />);
    await userEvent.setup().click(await screen.findByRole('button', { name: /Modelado I/ }));

    expect(await screen.findByRole('button', { name: /Comisión A/ })).toBeEnabled();
  });

  it('shows the server message when the enrollment is rejected for schedule overlap', async () => {
    useStudentWithOpenSection([SECTION_B]);
    server.use(
      http.post(`${API}/me/section-enrollments`, () =>
        HttpResponse.json(errorBody('SECTION_SCHEDULE_OVERLAP'), { status: 409 }),
      ),
    );
    renderWithProviders(<InscripcionMaterias carreraId={7} onCerrar={() => {}} />);
    const user = userEvent.setup();
    await user.click(await screen.findByRole('button', { name: /Modelado I/ }));
    await user.click(await screen.findByRole('button', { name: /Comisión B/ }));
    await user.click(screen.getByRole('button', { name: 'Confirmar inscripción' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'El horario de la comisión elegida se superpone con otra cursada del alumno.',
    );
  });

  it('given the enrollment is blocked by debt, when the student confirms, then offers asking for a habilitación and keeps confirm enabled', async () => {
    useStudentWithOpenSection([SECTION_B]);
    server.use(
      http.post(`${API}/me/section-enrollments`, () => HttpResponse.json(errorBody('SUBJECT_ENROLLMENT_BLOCKED_BY_DEBT'), { status: 409 })),
    );
    renderWithProviders(<InscripcionMaterias carreraId={7} onCerrar={() => {}} />);
    const user = userEvent.setup();
    await user.click(await screen.findByRole('button', { name: /Modelado I/ }));
    await user.click(await screen.findByRole('button', { name: /Comisión B/ }));
    await user.click(screen.getByRole('button', { name: 'Confirmar inscripción' }));

    expect(await screen.findByText('No podés anotarte: tenés cuotas vencidas por encima de lo permitido.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Pedir habilitación' })).toBeInTheDocument();
    expect(screen.queryByText('No pudimos completar la inscripción. Probá de nuevo.')).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Confirmar inscripción' })).toBeEnabled();
  });

  it('given the habilitación was approved for the period, when the student picks a section, then shows it approved until its expiry', async () => {
    useStudentWithOpenSection([SECTION_B]);
    server.use(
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
    renderWithProviders(<InscripcionMaterias carreraId={7} onCerrar={() => {}} />);
    const user = userEvent.setup();
    await user.click(await screen.findByRole('button', { name: /Modelado I/ }));
    await user.click(await screen.findByRole('button', { name: /Comisión B/ }));

    expect(await screen.findByText('Habilitada hasta el 28/02/2027.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Pedir habilitación' })).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Confirmar inscripción' })).toBeEnabled();
  });
});
