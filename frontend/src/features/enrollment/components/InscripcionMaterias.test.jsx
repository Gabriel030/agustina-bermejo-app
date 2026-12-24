import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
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

function useStudentWithOpenSection() {
  server.use(
    http.get(`${API}/me/program-enrollments`, () => HttpResponse.json([PROGRAM_ENROLLMENT])),
    http.get(`${API}/me/section-enrollments`, () => HttpResponse.json([])),
    http.get(`${API}/programs/:id/subjects`, () => HttpResponse.json([PROGRAM_SUBJECT])),
    http.get(`${API}/subjects/:id/sections`, ({ params }) =>
      HttpResponse.json(params.id === '81' ? [SECTION] : []),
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
      http.get(`${API}/me/modules`, () => HttpResponse.json({ billing: { mode: 'OFF' }, fiscalInvoicing: { enabled: false }, analytics: { enabled: false }, paymentMethods: [], billingNotifications: { enabled: false }, externalBilling: { enabled: false }, crm: { enabled: true } })),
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
});
