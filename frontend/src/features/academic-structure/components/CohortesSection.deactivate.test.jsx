import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { CohortesSection } from './CohortesSection';

const API = 'http://localhost:8080';

function cohort(deactivatedAt) {
  return {
    id: 5,
    programId: 7,
    label: 'Cohorte 5',
    ordenEnAnio: 1,
    cursadaStart: '2027-03-15',
    admissionStart: '2027-02-01',
    admissionEnd: '2027-03-31',
    admissionOpen: !deactivatedAt,
    intake: 'FIRST',
    planId: 3,
    planName: 'Plan 2024 v2',
    openedAt: '2027-01-10T08:00:00',
    deactivatedAt,
    responsiblePreceptors: [],
  };
}

function termCohort(deactivatedAt) {
  return {
    id: 5,
    programId: 7,
    termId: 2,
    code: '2027-1C',
    intake: 'FIRST',
    admissionStart: '2027-02-01',
    admissionEnd: '2027-03-31',
    cursadaStart: '2027-03-15',
    createdAt: '2026-12-01T10:00:00',
    planId: 3,
    openedAt: '2027-01-10T08:00:00',
    deactivatedAt,
  };
}

function mockCohort(deactivatedAt, calls) {
  server.use(
    http.get(`${API}/programs/7/cohorts`, () => HttpResponse.json([cohort(deactivatedAt)])),
    http.get(`${API}/cohorts/5/readiness`, () =>
      HttpResponse.json({ cohortId: 5, open: true, openedAt: '2027-01-10T08:00:00', ready: true, commissionsTotal: 0, commissionsWithoutPreceptor: 0, items: [] }),
    ),
    http.post(`${API}/cohorts/5/deactivate`, () => {
      calls.push('deactivate');
      return HttpResponse.json(termCohort('2027-01-20T10:00:00'));
    }),
    http.post(`${API}/cohorts/5/reactivate`, () => {
      calls.push('reactivate');
      return HttpResponse.json(termCohort(null));
    }),
  );
}

describe('CohortesSection — deactivate', () => {
  it('given an active cohort, when the director confirms the baja, then the deactivate endpoint is called', async () => {
    const calls = [];
    mockCohort(null, calls);
    const user = userEvent.setup();
    renderWithProviders(<CohortesSection programId={7} />);

    await user.click(await screen.findByRole('button', { name: 'Dar de baja' }));
    const dialog = await screen.findByRole('alertdialog');
    expect(within(dialog).getByText(/los alumnos ya inscriptos y el historial se conservan/i)).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Dar de baja la cohorte' }));

    await waitFor(() => expect(calls).toEqual(['deactivate']));
  });

  it('given a deactivated cohort, then it shows Inactiva and offers to reactivate it', async () => {
    const calls = [];
    mockCohort('2027-01-20T10:00:00', calls);
    const user = userEvent.setup();
    renderWithProviders(<CohortesSection programId={7} />);

    expect(await screen.findByText('Inactiva')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Reactivar' }));
    const dialog = await screen.findByRole('alertdialog');
    await user.click(within(dialog).getByRole('button', { name: 'Reactivar cohorte' }));

    await waitFor(() => expect(calls).toEqual(['reactivate']));
  });
});
