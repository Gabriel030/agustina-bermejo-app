import { afterEach, describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { AdministrativoHolidays } from '@/features/academic-structure/pages/AdministrativoHolidays';

const API = 'http://localhost:8080';

function respondWithHolidays({ current, next }) {
  server.use(
    http.get(`${API}/holidays`, ({ request }) => {
      const year = new URL(request.url).searchParams.get('year');
      return HttpResponse.json(year === '2026' ? current : next);
    }),
  );
}

const holiday = {
  id: 1,
  date: '2026-05-25',
  name: 'Revolución de Mayo',
  type: 'NATIONAL',
  description: '',
  scope: 'BOTH',
  affected: [],
  attendanceAffectedDates: [],
};

function renderAt(date) {
  vi.useFakeTimers({ toFake: ['Date'] });
  vi.setSystemTime(date);
  return renderWithProviders(<AdministrativoHolidays />, { route: '/administrativo/feriados' });
}

describe('AdministrativoHolidays next year alert', () => {
  afterEach(() => vi.useRealTimers());

  it('stays hidden before September even when next year has no holidays', async () => {
    respondWithHolidays({ current: [holiday], next: [] });
    renderAt(new Date(2026, 7, 31, 12));

    expect(await screen.findByText('1 feriado en 2026')).toBeInTheDocument();
    expect(screen.queryByText(/Faltan los feriados de 2027/)).not.toBeInTheDocument();
  });

  it('appears from September while next year has no holidays', async () => {
    respondWithHolidays({ current: [holiday], next: [] });
    renderAt(new Date(2026, 8, 1, 12));

    expect(await screen.findByText(/Faltan los feriados de 2027/)).toBeInTheDocument();
  });

  it('stays hidden from September when next year already has holidays', async () => {
    respondWithHolidays({ current: [holiday], next: [{ ...holiday, id: 2, date: '2027-05-25' }] });
    renderAt(new Date(2026, 11, 18, 12));

    expect(await screen.findByText('1 feriado en 2026')).toBeInTheDocument();
    expect(screen.queryByText(/Faltan los feriados de 2027/)).not.toBeInTheDocument();
  });
});
