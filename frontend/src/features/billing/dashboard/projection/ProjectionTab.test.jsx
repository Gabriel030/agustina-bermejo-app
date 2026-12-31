import { cloneElement, useState } from 'react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { formatMoney } from '@/lib/utils';
import { Button } from '@/components/ui/button';
import { ProjectionTab } from './ProjectionTab';
import { horizonMonthsOf } from './forecastView';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

vi.mock('recharts', async (importOriginal) => {
  const original = await importOriginal();
  return { ...original, ResponsiveContainer: ({ children }) => cloneElement(children, { width: 640, height: 260 }) };
});

const API = 'http://localhost:8080';
const FILTERS = { currency: 'ARS', currencyPending: false };
const ars = (amount) => formatMoney({ amount, currency: 'ARS' }).replace(/\s/g, ' ');

function ProgramSwitcher() {
  const [programId, setProgramId] = useState(14);
  return (
    <>
      <Button onClick={() => setProgramId(15)}>Otra carrera</Button>
      <ProjectionTab filters={{ ...FILTERS, programId }} />
    </>
  );
}

function renderTab(filters = FILTERS) {
  return renderWithProviders(<ProjectionTab filters={filters} />);
}

describe('ProjectionTab', () => {
  afterEach(() => {
  });

  it('given the default forecast, when the tab loads, then it shows the totals, the cutoff and the ceiling notice', async () => {
    renderTab();

    await screen.findByText('Es un techo.');
    expect(screen.getByText(ars('26700000.00'))).toBeInTheDocument();
    expect(screen.getByText(`Cobrado ${ars('18400000.00')} · pendiente ${ars('8300000.00')}`)).toBeInTheDocument();
    expect(screen.getByText('Corte al 21/12/2026')).toBeInTheDocument();
    expect(screen.getByText(/Escenario: Base/)).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Posibles' })).toBeInTheDocument();
  });

it('given the assumptions sheet, when mora and drops are applied, then the scenario is custom and the ceiling notice goes away', async () => {
  const user = userEvent.setup();
  let lastQuery = '';
  server.events.on('request:start', ({ request }) => {
    if (new URL(request.url).pathname === '/billing/forecast') lastQuery = new URL(request.url).search;
  });
  renderTab();
  await screen.findByText('Es un techo.');

  await user.click(screen.getByRole('button', { name: 'Supuestos' }));
  const mora = await screen.findByLabelText('Mora (%)');
  await user.clear(mora);
  await user.type(mora, '10');
  const drop = screen.getByLabelText('Bajas en 12 meses (%)');
  await user.clear(drop);
  await user.type(drop, '5');
  await user.click(screen.getByRole('button', { name: 'Aplicar' }));

  expect(await screen.findByText(/Escenario: a medida/)).toBeInTheDocument();
  await waitFor(() => expect(screen.queryByText('Es un techo.')).not.toBeInTheDocument());
  expect(lastQuery).toContain('moraPercent=10');
  expect(lastQuery).toContain('dropPercentYear=5');
  expect(lastQuery).not.toContain('dropPercent=');
  expect(lastQuery).not.toContain('scheduledIncreases');
});

it('given the base scenario, when the tab loads, then the request carries the programmed increase from the fourth month', async () => {
  let lastQuery = '';
  server.events.on('request:start', ({ request }) => {
    if (new URL(request.url).pathname === '/billing/forecast') lastQuery = new URL(request.url).search;
  });
  renderTab();

  await screen.findByText('Es un techo.');
  expect(lastQuery).toContain('increasePercent=8');
  expect(lastQuery).toContain(`increaseFrom=${horizonMonthsOf()[3]}`);
  expect(lastQuery).toContain('dropPercentYear=0');
});

it('given the assumptions sheet, when the pessimistic preset is chosen and applied, then the fields are filled and the scenario is named', async () => {
  const user = userEvent.setup();
  let lastQuery = '';
  server.events.on('request:start', ({ request }) => {
    if (new URL(request.url).pathname === '/billing/forecast') lastQuery = new URL(request.url).search;
  });
  renderTab();
  await screen.findByText('Es un techo.');

  await user.click(screen.getByRole('button', { name: 'Supuestos' }));
  await user.click(await screen.findByRole('button', { name: 'Pesimista' }));

  expect(screen.getByLabelText('Mora (%)')).toHaveValue('8');
  expect(screen.getByLabelText('Bajas en 12 meses (%)')).toHaveValue('6');
  expect(screen.getByLabelText('Aumento programado (%)')).toHaveValue('8');
  await user.click(screen.getByRole('button', { name: 'Aplicar' }));

  expect(await screen.findByText(/Escenario: Pesimista/)).toBeInTheDocument();
  expect(lastQuery).toContain('moraPercent=8');
  expect(lastQuery).toContain('dropPercentYear=6');
});

it('given a preset chosen, when a field is edited, then no preset stays selected', async () => {
  const user = userEvent.setup();
  renderTab();
  await screen.findByText('Es un techo.');

  await user.click(screen.getByRole('button', { name: 'Supuestos' }));
  const optimistic = await screen.findByRole('button', { name: 'Optimista' });
  await user.click(optimistic);
  expect(optimistic).toHaveAttribute('aria-pressed', 'true');
  await user.type(screen.getByLabelText('Mora (%)'), '5');

  expect(optimistic).toHaveAttribute('aria-pressed', 'false');
  expect(screen.getByRole('button', { name: 'Base' })).toHaveAttribute('aria-pressed', 'false');
});

it('given the forecast, when the tab loads, then three KPIs show the total, collected and issued, and who stops paying', async () => {
  renderTab();

  await screen.findByText('Es un techo.');
  expect(screen.getByText('Proyectado 12 meses')).toBeInTheDocument();
  expect(screen.getByText('Cobrado y emitido')).toBeInTheDocument();
  expect(screen.getByText('Dejan de pagar')).toBeInTheDocument();
  expect(await screen.findByText('38')).toBeInTheDocument();
  expect(screen.getByText('egresan')).toBeInTheDocument();
  expect(screen.getByText(`−${ars('3420000.00')} por mes desde ago 27`)).toBeInTheDocument();
});

it('given nobody ends, when the tab loads, then the third KPI reads Nadie without a caption', async () => {
  renderTab({ ...FILTERS, programId: 14 });

  await screen.findByText('Es un techo.');
  expect(await screen.findByText('Nadie')).toBeInTheDocument();
  expect(screen.queryByText(/por mes desde/)).not.toBeInTheDocument();
});

  it('given a mora over 100, when typed, then Aplicar stays disabled and the error is shown', async () => {
    const user = userEvent.setup();
    renderTab();
    await screen.findByText('Es un techo.');

    await user.click(screen.getByRole('button', { name: 'Supuestos' }));
    const mora = await screen.findByLabelText('Mora (%)');
    await user.clear(mora);
    await user.type(mora, '150');

    expect(screen.getByText('Tiene que ser un número entre 0 y 100.')).toBeInTheDocument();
    expect(mora).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByRole('button', { name: 'Aplicar' })).toBeDisabled();
  });

  it('given a program in scope, when the tab loads, then the request is narrowed to it', async () => {
    let lastQuery = '';
    server.events.on('request:start', ({ request }) => {
      if (new URL(request.url).pathname === '/billing/forecast') lastQuery = new URL(request.url).search;
    });
    renderTab({ ...FILTERS, programId: 14 });

    await screen.findByText('Es un techo.');
    expect(lastQuery).toContain('programId=14');
    expect(lastQuery).toContain('months=12');
  });

  it('given another program, when the scope changes, then the previous forecast is not shown while the new one loads', async () => {
    const user = userEvent.setup();
    renderWithProviders(<ProgramSwitcher />);
    await screen.findByText('Es un techo.');
    server.use(http.get(`${API}/billing/forecast`, () => new Promise(() => {})));

    await user.click(screen.getByRole('button', { name: 'Otra carrera' }));

    expect(await screen.findByText('Calculando…')).toBeInTheDocument();
    expect(screen.queryByText('Es un techo.')).not.toBeInTheDocument();
  });

  it('given the forecast fails, when the tab loads, then it offers to retry', async () => {
    server.use(http.get(`${API}/billing/forecast`, () => new HttpResponse(null, { status: 500 })));
    renderTab();

    expect(await screen.findByRole('button', { name: /Reintentar/ })).toBeInTheDocument();
  });

  it('given the currency is still being resolved, when the tab renders, then it does not ask for the forecast yet', async () => {
    let requested = false;
    server.events.on('request:start', ({ request }) => {
      if (request.url.includes('/billing/forecast')) requested = true;
    });
    renderTab({ currencyPending: true });

    expect(screen.getByText('Calculando…')).toBeInTheDocument();
    await new Promise((resolve) => setTimeout(resolve, 50));
    expect(requested).toBe(false);
    server.events.removeAllListeners();
  });
});
