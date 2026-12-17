import { describe, expect, it } from 'vitest';
import { Route, Routes } from 'react-router-dom';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { roleRoutesFor } from '@/routes/featureRoutes';
import { ROLE_CONFIG } from '@/routes/roleConfig';
import { BillingRunsPage } from './BillingRunsPage';
import { BillingRunDetailPage } from './BillingRunDetailPage';
import { failingNight, night, step } from './billingRunFixtures';
import { countRunsByFilter, searchRunsByDate } from './runFilters';
import { formatRunDuration } from './nightlyRunLabels';

const API = 'http://localhost:8080';

function useRuns(runs) {
  server.use(http.get(`${API}/billing-runs`, () => HttpResponse.json(runs)));
}

function renderRunsAt(route = '/corridas-de-facturacion') {
  return renderWithProviders(
    <Routes>
      <Route path="corridas-de-facturacion" element={<BillingRunsPage />} />
      <Route path="corridas-de-facturacion/:nightlyRunId" element={<BillingRunDetailPage />} />
    </Routes>,
    { route },
  );
}

describe('BillingRunsPage', () => {
  it('lists each run with its number, type, date, duration, processed, errors and status', async () => {
    useRuns([night(), failingNight]);
    renderRunsAt();

    const row = (await screen.findByText('Corrida n.° 11')).closest('tr');
    const cells = within(row).getAllByRole('cell');

    expect(cells[1]).toHaveTextContent('Nocturna');
    expect(cells[2]).toHaveTextContent('27/10/2026 · 03:00 h');
    expect(cells[3]).toHaveTextContent('4 min');
    expect(cells[4]).toHaveTextContent('1.205');
    expect(cells[5]).toHaveTextContent('1');
    expect(cells[6]).toHaveTextContent('Con errores');
  });

  it('filters the runs by status from the segmented control with a count on each option', async () => {
    useRuns([night(), failingNight]);
    const user = userEvent.setup();
    renderRunsAt();

    expect(await screen.findByRole('button', { name: /Completadas\s*1/ })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Con errores\s*1/ }));

    expect(screen.getByText('Corrida n.° 11')).toBeInTheDocument();
    expect(screen.queryByText('Corrida n.° 10')).not.toBeInTheDocument();
  });

  it('searches the runs by date', async () => {
    useRuns([night(), failingNight]);
    const user = userEvent.setup();
    renderRunsAt();

    await screen.findByText('Corrida n.° 10');
    await user.type(screen.getByRole('searchbox', { name: 'Buscar por fecha' }), '27/10');

    expect(screen.getByText('Corrida n.° 11')).toBeInTheDocument();
    expect(screen.queryByText('Corrida n.° 10')).not.toBeInTheDocument();
  });

  it('opens the run detail when its row is clicked', async () => {
    useRuns([night(), failingNight]);
    server.use(http.get(`${API}/billing-runs/11/steps/ACCOUNT_CONSISTENCY/items`, () => HttpResponse.json([])));
    const user = userEvent.setup();
    renderRunsAt();

    await user.click(await screen.findByText('Corrida n.° 11'));

    expect(await screen.findByRole('heading', { name: 'Corrida n.° 11' })).toBeInTheDocument();
    expect(screen.getByText('Consistencia de cuentas')).toBeInTheDocument();
  });

  it('pages the runs by 10 and says how many there are', async () => {
    const runs = Array.from({ length: 60 }, (_, index) => night({ id: 100 + index, businessDate: `2026-09-${String((index % 28) + 1).padStart(2, '0')}`, steps: [step({ id: 500 + index })] }));
    useRuns(runs);
    const user = userEvent.setup();
    renderRunsAt();

    expect(await screen.findByText('Mostrando 1–10 de 60')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Siguiente/ }));

    expect(await screen.findByText('Mostrando 11–20 de 60')).toBeInTheDocument();
  });

  it('shows an empty state when there are no runs', async () => {
    useRuns([]);
    renderRunsAt();

    expect(await screen.findByText('Todavía no hay corridas registradas')).toBeInTheDocument();
  });

  it('shows an error with a retry that loads the runs', async () => {
    server.use(http.get(`${API}/billing-runs`, () => new HttpResponse(null, { status: 500 })));
    const user = userEvent.setup();
    renderRunsAt();

    expect(await screen.findByText('No pudimos cargar las corridas de facturación')).toBeInTheDocument();
    useRuns([night()]);
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Corrida n.° 10')).toBeInTheDocument();
  });

  it('shows a loading skeleton while the runs load', () => {
    server.use(http.get(`${API}/billing-runs`, () => new Promise(() => {})));
    renderRunsAt();

    expect(document.querySelector('[aria-busy="true"]')).not.toBeNull();
  });
});

describe('nightly run helpers', () => {
  it('counts the runs of each status filter, grouping failed runs under errors', () => {
    const runs = [{ status: 'COMPLETED' }, { status: 'COMPLETED_WITH_ERRORS' }, { status: 'FAILED' }, { status: 'RUNNING' }];

    expect(countRunsByFilter(runs)).toEqual({ all: 4, completed: 1, withErrors: 2, running: 1 });
  });

  it('searches runs by the date shown in the list', () => {
    const runs = [night({ businessDate: '2026-10-28' }), night({ id: 11, businessDate: '2026-10-27' })];

    expect(searchRunsByDate(runs, ' 27/10/2026 ').map((run) => run.id)).toEqual([11]);
    expect(searchRunsByDate(runs, '  ')).toHaveLength(2);
  });

  it('formats durations in minutes, or in seconds under a minute', () => {
    expect(formatRunDuration(252)).toBe('4 min');
    expect(formatRunDuration(45)).toBe('45 s');
    expect(formatRunDuration(null)).toBe('—');
  });
});

describe('nightly runs access by role', () => {
  it.each(['administrativo', 'director'])('%s has the route and the menu entry', (role) => {
    expect(roleRoutesFor(role).map((route) => route.path)).toContain('corridas-de-facturacion');
    expect(ROLE_CONFIG[role].pages).toContain('corridas-de-facturacion');
  });

  it.each(['alumno', 'docente', 'preceptor'])('%s has neither the route nor the menu entry', (role) => {
    expect(roleRoutesFor(role).map((route) => route.path)).not.toContain('corridas-de-facturacion');
    expect(ROLE_CONFIG[role].pages).not.toContain('corridas-de-facturacion');
  });
});
