import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { roleRoutesFor } from '@/routes/featureRoutes';
import { ROLE_CONFIG } from '@/routes/roleConfig';
import { MonthlyRunPage } from './MonthlyRunPage';
import { RunCounterCards } from './RunCounterCards';
import { RunSupervisionBanner } from './RunSupervisionBanner';
import { countProblemItems, currentPeriod, formatPeriod, nextAutomaticIssuance } from './monthlyRunLabels';

const API = 'http://localhost:8080';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: ['ADMINISTRATIVO'] }, roles: ['ADMINISTRATIVO'] }),
}));
const PERIOD = currentPeriod();

function run(overrides) {
  return {
    id: 7,
    period: `${PERIOD}-01`,
    businessDate: `${PERIOD}-01`,
    pricingDate: `${PERIOD}-01`,
    issuanceMode: 'DIRECT',
    failureCode: 'NONE',
    mode: 'REAL',
    trigger: 'SCHEDULED',
    status: 'COMPLETED_WITH_FAILURES',
    startedAt: `${PERIOD}-01T03:00:00`,
    finishedAt: `${PERIOD}-01T03:10:00`,
    counters: { issued: 430, failed: 5, retriesExhausted: 2, alreadyIssued: 12, notApplicable: 0 },
    issuedTotal: { amount: '29240000.00', currency: 'ARS' },
    ...overrides,
  };
}

function item(overrides) {
  return { id: 1, enrollmentId: 501, enrollmentType: 'PROGRAM', result: 'FAILED', attempts: 2, errorCode: 'PRICE_MISSING', decisionCode: 'NONE', message: 'Falta el precio', nextRetryAt: `${PERIOD}-02T03:00:00`, invoiceIds: [], studentName: `Alumno ${overrides?.id ?? 1}`, studentEmail: `alumno${overrides?.id ?? 1}@demo.local`, feeType: 'MONTHLY_INSTALLMENT', amount: { amount: '68000.00', currency: 'ARS' }, ...overrides };
}

function mockRuns(runs, items = [], total = items.length) {
  server.use(
    http.get(`${API}/monthly-invoice-runs`, () => HttpResponse.json(runs, { headers: { 'X-Total-Count': String(runs.length) } })),
    http.get(`${API}/monthly-invoice-runs/:runId/items`, () => HttpResponse.json(items, { headers: { 'X-Total-Count': String(total) } })),
  );
}

describe('MonthlyRunPage', () => {
  it('shows counters and items translated to Spanish with the shown range of the total', async () => {
    mockRuns([run()], [item(), item({ id: 2, enrollmentId: 502, result: 'RETRIES_EXHAUSTED' })], 437);
    renderWithProviders(<MonthlyRunPage />);

    expect(await screen.findByText('Alumno 1')).toBeInTheDocument();
    expect(screen.getByText('alumno1@demo.local')).toBeInTheDocument();
    expect(screen.getAllByText('Cuota mensual').length).toBeGreaterThan(0);
    expect(screen.getAllByText('$ 68.000').length).toBeGreaterThan(0);
    expect(screen.getByTestId('counter-issued')).toHaveTextContent('430');
    expect(screen.getByTestId('counter-failed')).toHaveTextContent('2');
    expect(screen.getByTestId('counter-issued-total')).toHaveTextContent('$ 29.240.000');
    expect(screen.queryByText('Falladas')).not.toBeInTheDocument();
    expect(screen.getByText('Ya emitidas antes: 12')).toBeInTheDocument();
    expect(screen.getByText('Pendientes de reintento: 5')).toBeInTheDocument();
    expect(screen.getByText(/Próxima emisión automática/)).toBeInTheDocument();
    expect(screen.getByText('Mostrando 1–10 de 437')).toBeInTheDocument();
    expect(screen.getByText('Página 1 de 44')).toBeInTheDocument();
    expect(screen.getAllByText('Con error').length).toBeGreaterThan(1);
    expect(screen.getByText('Con fallas')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('asks the server for the next page of 10 items and never offers "Ver más"', async () => {
    const requested = [];
    mockRuns([run()], [item()], 60);
    server.use(
      http.get(`${API}/monthly-invoice-runs/:runId/items`, ({ request }) => {
        const params = new URL(request.url).searchParams;
        requested.push({ page: params.get('page'), size: params.get('size') });
        const id = Number(params.get('page')) + 1;
        return HttpResponse.json([item({ id, enrollmentId: 500 + id })], { headers: { 'X-Total-Count': '60' } });
      }),
    );
    renderWithProviders(<MonthlyRunPage />);

    expect(await screen.findByText('Mostrando 1–10 de 60')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Ver más' })).not.toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: /Siguiente/ }));

    expect(await screen.findByText('Alumno 2')).toBeInTheDocument();
    expect(requested).toEqual([
      { page: '0', size: '10' },
      { page: '1', size: '10' },
    ]);
    expect(screen.getByText('Mostrando 11–20 de 60')).toBeInTheDocument();
  });

  it('paginates the history of previous runs by 10 with the shown range', async () => {
    const previous = Array.from({ length: 30 }, (_, index) => run({ id: 100 + index, period: `2025-${String((index % 12) + 1).padStart(2, '0')}-01` }));
    mockRuns([run(), ...previous], [item()]);
    renderWithProviders(<MonthlyRunPage />);

    await userEvent.click(await screen.findByRole('tab', { name: 'Historial' }));

    expect(await screen.findByText('Mostrando 1–10 de 30')).toBeInTheDocument();
    expect(screen.getAllByRole('row')).toHaveLength(11);
  });

  it('shows the missed run banner when the current period has no real run', async () => {
    mockRuns([]);
    renderWithProviders(<MonthlyRunPage />);

    expect(await screen.findByRole('alert')).toHaveTextContent(`La emisión mensual de ${formatPeriod(PERIOD)} todavía no corrió.`);
    expect(screen.getByText(`No hay corrida de ${formatPeriod(PERIOD)}`)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Simular emisión' })).toBeEnabled();
  });

  it('ignores simulation runs when looking for the real run of the period', async () => {
    mockRuns([run({ id: 9, mode: 'SIMULATION' })]);
    renderWithProviders(<MonthlyRunPage />);

    expect(await screen.findByRole('alert')).toBeInTheDocument();
  });

  it('disables the simulate button while the run is in progress', async () => {
    mockRuns([run({ status: 'RUNNING' })]);
    renderWithProviders(<MonthlyRunPage />);

    await screen.findByText('En curso');
    expect(screen.getByRole('button', { name: 'Simular emisión' })).toBeDisabled();
    expect(screen.queryByRole('progressbar')).not.toBeInTheDocument();
    expect(screen.getByText('Procesando…')).toBeInTheDocument();
    expect(screen.getByTestId('run-progress-processed').closest('[aria-busy="true"]')).not.toBeNull();
    expect(screen.getByTestId('run-progress-processed')).toHaveTextContent('449');
    expect(screen.queryByTestId('counter-issued')).not.toBeInTheDocument();
  });

  it('shows an error state with retry when the run cannot be loaded', async () => {
    server.use(http.get(`${API}/monthly-invoice-runs`, () => new HttpResponse(null, { status: 500 })));
    renderWithProviders(<MonthlyRunPage />);

    expect(await screen.findByText('No pudimos cargar la corrida del período.')).toBeInTheDocument();
  });

  it('retries a single item from its detail', async () => {
    const retried = vi.fn();
    mockRuns([run()], [item()]);
    server.use(
      http.post(`${API}/monthly-invoice-runs/7/items/1/retries`, () => {
        retried();
        return HttpResponse.json(item({ result: 'ISSUED' }));
      }),
    );
    renderWithProviders(<MonthlyRunPage />);

    await userEvent.click(await screen.findByRole('button', { name: 'Ver detalle de Alumno 1' }));
    await userEvent.click(await screen.findByRole('button', { name: /Reintentar ahora/ }));

    await waitFor(() => expect(retried).toHaveBeenCalledTimes(1));
  });

  it('shows the reason under the state of an item with error', async () => {
    mockRuns([run()], [item({ result: 'RETRIES_EXHAUSTED', message: 'Falta el CUIL del alumno' })]);
    renderWithProviders(<MonthlyRunPage />);

    expect(await screen.findByText('Falta el CUIL del alumno')).toBeInTheDocument();
  });

  it('filters by state asking the server for that result', async () => {
    const results = [];
    mockRuns([run()], [item()]);
    server.use(
      http.get(`${API}/monthly-invoice-runs/:runId/items`, ({ request }) => {
        results.push(new URL(request.url).searchParams.get('result'));
        return HttpResponse.json([item()], { headers: { 'X-Total-Count': '1' } });
      }),
    );
    renderWithProviders(<MonthlyRunPage />);

    await userEvent.click(await screen.findByRole('button', { name: /Con error/ }));

    await waitFor(() => expect(results).toContain('RETRIES_EXHAUSTED'));
  });

  it('searches students by name or email among the loaded items', async () => {
    mockRuns([run()], [item({ id: 1, studentName: 'Ivan Sosa' }), item({ id: 2, studentName: 'Noelia Paz', studentEmail: 'noelia@demo.local' })]);
    renderWithProviders(<MonthlyRunPage />);

    await userEvent.type(await screen.findByRole('searchbox', { name: 'Buscar por alumno' }), 'noelia');

    expect(await screen.findByText('Noelia Paz')).toBeInTheDocument();
    expect(screen.queryByText('Ivan Sosa')).not.toBeInTheDocument();
  });

  it('shows "Ejecutar emisión ahora" enabled only for the director with the reason otherwise', async () => {
    mockRuns([run()], [item()]);
    renderWithProviders(<MonthlyRunPage />);

    const execute = await screen.findByRole('button', { name: 'Ejecutar emisión ahora' });
    expect(execute).toBeDisabled();
    expect(screen.getByText('La emisión la hace dirección.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Simular emisión' })).toBeEnabled();
  });
});

describe('RunSupervisionBanner', () => {
  it('stays hidden for a past period without run', () => {
    renderWithProviders(<RunSupervisionBanner period="2026-01" run={null} isCurrentPeriod={false} />);
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('warns when the current run failed', () => {
    renderWithProviders(<RunSupervisionBanner period={PERIOD} run={run({ status: 'FAILED', failureCode: 'BOOM' })} isCurrentPeriod />);
    expect(screen.getByRole('alert')).toHaveTextContent('falló (BOOM)');
  });

  it('stays hidden when the current run completed', () => {
    renderWithProviders(<RunSupervisionBanner period={PERIOD} run={run()} isCurrentPeriod />);
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });
});

describe('RunCounterCards and labels', () => {
  it('defaults missing counters to zero', () => {
    renderWithProviders(<RunCounterCards counters={undefined} />);
    expect(screen.getByTestId('counter-issued')).toHaveTextContent('0');
  });

  it('adds failed and exhausted items as problems', () => {
    expect(countProblemItems(run())).toBe(7);
    expect(countProblemItems(null)).toBe(0);
  });
});

describe('monthly run access by role', () => {
  it.each(['administrativo', 'director'])('%s has the route and the menu entry', (role) => {
    expect(roleRoutesFor(role).map((route) => route.path)).toContain('emision-mensual');
    expect(ROLE_CONFIG[role].pages).toContain('emision-mensual');
  });

  it.each(['alumno', 'docente', 'preceptor'])('%s is blocked', (role) => {
    expect(roleRoutesFor(role).map((route) => route.path)).not.toContain('emision-mensual');
    expect(ROLE_CONFIG[role].pages).not.toContain('emision-mensual');
  });
});

describe('nextAutomaticIssuance', () => {
  it('points at the first of the next month at 04:00', () => {
    expect(nextAutomaticIssuance(new Date(2026, 11, 21, 10, 0))).toBe('1 de enero de 2027, 04:00');
  });

  it('points at today when it is the first of the month before 04:00', () => {
    expect(nextAutomaticIssuance(new Date(2026, 11, 1, 3, 0))).toBe('1 de diciembre de 2026, 04:00');
  });
});
