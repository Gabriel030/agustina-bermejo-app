import { describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { Resumen } from '@/features/crm/pages/Resumen';

vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));

const API = 'http://localhost:8080';

const summary = {
  total: 130,
  unassigned: 9,
  notContactedOverThreeDays: 23,
  averageHoursToFirstContact: 43.2,
  byStage: [
    { stage: 'NEW', total: 40 },
    { stage: 'CONTACTED', total: 30 },
    { stage: 'MEETING', total: 20 },
    { stage: 'DOCUMENTATION', total: 10 },
    { stage: 'APPLICATION_SUBMITTED', total: 6 },
    { stage: 'ENROLLED', total: 14 },
    { stage: 'LOST', total: 10 },
  ],
  bySource: [
    { source: 'WEB', total: 50 },
    { source: null, total: 3 },
  ],
  byAssignee: [{ personId: 7, personName: 'Paz, Lucía', total: 20 }],
  lossReasons: [{ reason: 'COST', total: 4 }],
  registeredByMonth: [{ month: '2026-11', total: 12 }],
};

function giveSummary(body = summary, status = 200) {
  server.use(
    http.get(`${API}/prospects/summary`, () => (status === 200 ? HttpResponse.json(body) : new HttpResponse(null, { status }))),
    http.get(`${API}/prospect-tasks/mine/facets`, () =>
      status === 200
        ? HttpResponse.json({ total: 8, due: [{ value: 'OVERDUE', count: 2 }, { value: 'TODAY', count: 6 }, { value: 'UPCOMING', count: 0 }] })
        : new HttpResponse(null, { status }),
    ),
  );
}

describe('Resumen', () => {
  it('shows the five indicators as links to the filtered lists', async () => {
    giveSummary();
    renderWithProviders(<Resumen />, { route: '/director/crm/resumen' });

    const active = await screen.findByRole('link', { name: /Interesados activos/ });
    expect(within(active).getByText('106')).toBeInTheDocument();
    expect(active).toHaveAttribute('href', expect.stringContaining('/crm/interesados?f_stage=NEW,CONTACTED,MEETING,DOCUMENTATION,APPLICATION_SUBMITTED'));
    expect(screen.getByRole('link', { name: /Sin contactar/ })).toHaveAttribute('href', expect.stringContaining('f_lastContactAt=NEVER,BETWEEN_3_AND_7_DAYS,OVER_7_DAYS'));
    expect(screen.getByRole('link', { name: /Nadie los atiende/ })).toHaveAttribute('href', expect.stringContaining('f_assignee=none'));
    expect(await screen.findByRole('link', { name: /Mis tareas hoy/ })).toHaveTextContent('6');
    expect(screen.getByRole('link', { name: /Vencidas/ })).toHaveTextContent('2');
  });

  it('describes every chart with its values and shows the first contact time in days', async () => {
    giveSummary();
    renderWithProviders(<Resumen />, { route: '/director/crm/resumen' });

    expect(await screen.findByRole('img', { name: /Embudo: Nuevo 40, Contactado 30/ })).toBeInTheDocument();
    expect(screen.getByRole('img', { name: /Por responsable: Paz, Lucía 20, Sin asignar 9/ })).toBeInTheDocument();
    expect(screen.getByRole('img', { name: /Motivos de pérdida: Costo 4/ })).toBeInTheDocument();
    expect(screen.getByText('1,8')).toBeInTheDocument();
  });

  it('keeps the empty chart states readable when there is no data yet', async () => {
    giveSummary({ ...summary, bySource: [], lossReasons: [], registeredByMonth: [], averageHoursToFirstContact: null });
    renderWithProviders(<Resumen />, { route: '/director/crm/resumen' });

    expect(await screen.findByText('Todavía no hay interesados perdidos')).toBeInTheDocument();
    expect(screen.getByText('Todavía no hay contactos registrados.')).toBeInTheDocument();
  });

  it('shows the no-access state on 403', async () => {
    giveSummary(summary, 403);
    renderWithProviders(<Resumen />, { route: '/director/crm/resumen' });

    expect(await screen.findByText('No tenés acceso al CRM')).toBeInTheDocument();
  });
});
