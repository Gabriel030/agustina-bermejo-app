import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { myModulesFixture } from '@/test/fixtures/myModules';
import { errorBody } from '@/test/fixtures/errors';
import { FinancieroTab } from '@/features/identity/pages/tabs/FinancieroTab';

const API = 'http://localhost:8080';

const standing = (enrollmentId, status) => ({ enrollmentId, status, studentId: 9, suspendedSince: status === 'SUSPENDED' ? '2026-12-01' : null });

function mockPreceptor({ mode = 'MIRROR', programs, standings, paidExternally = false }) {
  const calls = [];
  server.use(
    http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture(mode))),
    http.get(`${API}/students/9/mirror-external-payer/status`, () => HttpResponse.json({ paidExternally })),
    http.get(`${API}/students/9/program-enrollments`, () => HttpResponse.json(programs)),
    http.get(`${API}/program-enrollments/:id/payment-standing`, ({ params }) => {
      calls.push(Number(params.id));
      const found = standings[params.id];
      if (!found) return HttpResponse.json(errorBody('ENROLLMENT_PAYMENT_STANDING_NOT_FOUND'), { status: 404 });
      return HttpResponse.json(standing(Number(params.id), found));
    }),
  );
  return calls;
}

const PROGRAM = (id, programName, status = 'ENROLLED') => ({ id, programId: id, programName, status });

describe('PaymentStandingPills in the preceptor financial tab', () => {
  it('shows the standing next to the paid externally pill and the mark does not change it', async () => {
    mockPreceptor({ programs: [PROGRAM(4, 'Tecnicatura')], standings: { 4: 'OVERDUE' }, paidExternally: true });
    renderWithProviders(<FinancieroTab studentId={9} roleBase="preceptor" />);

    const section = await screen.findByLabelText('Situación de pago');
    expect(await within(section).findByText('En mora')).toBeInTheDocument();
    expect(await within(section).findByText('Paga por fuera')).toBeInTheDocument();
    expect(within(section).queryByText('Al día')).not.toBeInTheDocument();
  });

  it('shows up to date when the enrollment has no debt and no mark', async () => {
    mockPreceptor({ programs: [PROGRAM(4, 'Tecnicatura')], standings: { 4: 'UP_TO_DATE' } });
    renderWithProviders(<FinancieroTab studentId={9} roleBase="preceptor" />);

    const section = await screen.findByLabelText('Situación de pago');
    expect(await within(section).findByText('Al día')).toBeInTheDocument();
    expect(within(section).queryByText('Paga por fuera')).not.toBeInTheDocument();
  });

  it('names the career on each pill when the student has several active enrollments', async () => {
    const calls = mockPreceptor({
      programs: [PROGRAM(4, 'Tecnicatura'), PROGRAM(5, 'Licenciatura'), PROGRAM(6, 'Diplomatura', 'WITHDRAWN')],
      standings: { 4: 'UP_TO_DATE', 5: 'OVERDUE', 6: 'OVERDUE' },
    });
    renderWithProviders(<FinancieroTab studentId={9} roleBase="preceptor" />);

    const section = await screen.findByLabelText('Situación de pago');
    expect(await within(section).findByText('Tecnicatura: Al día')).toBeInTheDocument();
    expect(within(section).getByText('Licenciatura: En mora')).toBeInTheDocument();
    expect(within(section).queryByText(/Diplomatura/)).not.toBeInTheDocument();
    expect(calls).not.toContain(6);
  });

  it('hides an enrollment outside the preceptor scope without breaking the others', async () => {
    mockPreceptor({ programs: [PROGRAM(4, 'Tecnicatura'), PROGRAM(5, 'Licenciatura')], standings: { 5: 'OVERDUE' } });
    renderWithProviders(<FinancieroTab studentId={9} roleBase="preceptor" />);

    const section = await screen.findByLabelText('Situación de pago');
    expect(await within(section).findByText('En mora')).toBeInTheDocument();
    expect(within(section).queryByText(/Tecnicatura/)).not.toBeInTheDocument();
  });

  it('calls no standing endpoint and shows no standing when billing is off', async () => {
    const calls = mockPreceptor({ mode: 'OFF', programs: [PROGRAM(4, 'Tecnicatura')], standings: { 4: 'OVERDUE' }, paidExternally: true });
    renderWithProviders(<FinancieroTab studentId={9} roleBase="preceptor" />);

    const section = await screen.findByLabelText('Situación de pago');
    expect(await within(section).findByText('Paga por fuera')).toBeInTheDocument();
    await waitFor(() => expect(within(section).queryByText('En mora')).not.toBeInTheDocument());
    expect(calls).toEqual([]);
  });
});
