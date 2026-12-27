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
    expect(screen.getByText(ars('18400000.00'))).toBeInTheDocument();
    expect(screen.getByText(ars('8300000.00'))).toBeInTheDocument();
    expect(screen.getByText('Corte al 21/12/2026')).toBeInTheDocument();
    expect(screen.getByText(/Escenario: Techo, sin mora ni bajas/)).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Posibles' })).toBeInTheDocument();
  });

  it('given the assumptions sheet, when mora and drops are applied, then the scenario changes and the ceiling notice goes away', async () => {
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
    const drop = screen.getByLabelText('Bajas por mes (%)');
    await user.clear(drop);
    await user.type(drop, '5');
    await user.click(screen.getByRole('button', { name: 'Aplicar' }));

    expect(await screen.findByText(/Escenario: Mora 10 % y bajas 5 % por mes/)).toBeInTheDocument();
    await waitFor(() => expect(screen.queryByText('Es un techo.')).not.toBeInTheDocument());
    expect(lastQuery).toContain('moraPercent=10');
    expect(lastQuery).toContain('dropPercent=5');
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
