import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { Presupuesto } from '@/features/crm/pages/Presupuesto';

vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));

const API = 'http://localhost:8080';
const money = (amount) => ({ amount, currency: 'ARS' });

function budget(patch) {
  return {
    id: 1,
    line: 'CAMPAIGNS',
    year: 2026,
    periodStart: '2026-01-01',
    periodEnd: '2026-12-31',
    limit: money('1200000.00'),
    reserved: money('240000.00'),
    consumed: money('560000.00'),
    usageLevel: 'NORMAL',
    exceeded: money('0.00'),
    remaining: money('400000.00'),
    discountRate: null,
    totalDiscountRate: 12.5,
    version: 3,
    createdByPersonId: 7,
    createdByName: 'Paz, Lucía',
    createdAt: '2026-10-01T10:00:00Z',
    ...patch,
  };
}

const matricula = budget({ discountRate: 10 });
const becas = budget({
  id: 2,
  line: 'SCHOLARSHIPS',
  limit: money('4800000.00'),
  reserved: money('1200000.00'),
  consumed: money('3600000.00'),
  usageLevel: 'CEILING_REACHED',
  exceeded: money('450000.00'),
  remaining: money('0.00'),
});

const facets = {
  total: 2,
  line: [
    { value: 'CAMPAIGNS', count: 1 },
    { value: 'SCHOLARSHIPS', count: 1 },
  ],
  year: [{ value: 2026, count: 2 }],
};

function page(items) {
  return { items, page: 0, size: 25, totalElements: items.length };
}

function useBudgets({ manage = true, items = [matricula, becas], seen = [] } = {}) {
  server.use(
    http.get(`${API}/me/permissions`, () =>
      HttpResponse.json({ permissionCodes: manage ? ['crm.read_budget', 'crm.manage_budget'] : ['crm.read_budget'] }),
    ),
    http.get(`${API}/discount-budgets`, ({ request }) => {
      seen.push(new URL(request.url).searchParams);
      return HttpResponse.json(page(items));
    }),
    http.get(`${API}/discount-budgets/facets`, () => HttpResponse.json(facets)),
  );
}

function renderPage(route = '/director/crm/presupuesto?year=2026') {
  return renderWithProviders(<Presupuesto />, { route });
}

describe('Presupuesto', () => {
  it('shows the totals of the period and one row per line', async () => {
    useBudgets();
    renderPage();

    const table = await screen.findByRole('table');
    expect(await within(table).findByText('Promociones de campañas')).toBeInTheDocument();
    expect(within(table).getByText('Becas')).toBeInTheDocument();
    expect(await screen.findByText('Tope total')).toBeInTheDocument();
    expect(screen.getByText('Fuera del tope, aprobado por Dirección')).toBeInTheDocument();
    expect(screen.getByText(/Año 2026/)).toBeInTheDocument();
  });

  it('writes the exact use of each budget in text and not only with color', async () => {
    useBudgets();
    renderPage();

    const bar = await screen.findByRole('img', { name: /Promociones de campañas: consumido/ });
    expect(bar).toHaveAccessibleName(/por excepción/);
    expect(screen.getAllByText('Consumido').length).toBeGreaterThan(0);
    expect(screen.getByText('67 % usado')).toBeInTheDocument();
  });

  it('turns the use amber only when the backend flags the budget', async () => {
    useBudgets({
      items: [
        budget({ id: 3, usageLevel: 'WARNING', consumed: money('900000.00'), reserved: money('100000.00') }),
        budget({ id: 4, usageLevel: 'NORMAL', consumed: money('1140000.00'), reserved: money('0.00') }),
      ],
    });
    renderPage();

    expect(await screen.findByText('83 % usado')).toHaveClass('text-warning-ink');
    expect(screen.getByText('95 % usado')).not.toHaveClass('text-warning-ink');
  });

  it('warns with a notice about each budget near or at its ceiling and not about the rest', async () => {
    useBudgets({
      items: [
        budget({ id: 3, line: 'CAMPAIGNS', usageLevel: 'WARNING', consumed: money('900000.00'), reserved: money('100000.00') }),
        becas,
        budget({ id: 5, line: 'INDIVIDUAL_OFFERS', usageLevel: 'NORMAL' }),
      ],
    });
    renderPage();

    expect(await screen.findByText(/Promociones de campañas está cerca del tope/)).toBeInTheDocument();
    expect(screen.getByText(/Becas alcanzó su tope/)).toBeInTheDocument();
    expect(screen.queryByText(/Ofertas individuales está/)).not.toBeInTheDocument();
    expect(screen.getByText('Cerca del tope')).toBeInTheDocument();
    expect(screen.getByText('Tope alcanzado')).toBeInTheDocument();
  });

  it('shows the discount of each line and the total of the period, with a dash when a line has none', async () => {
    useBudgets();
    renderPage();

    const table = await screen.findByRole('table');
    const campaignsRow = (await within(table).findByText('Promociones de campañas')).closest('tr');
    const scholarshipsRow = within(table).getByText('Becas').closest('tr');
    expect(within(campaignsRow).getByText('10 %')).toBeInTheDocument();
    expect(within(scholarshipsRow).getByText('—')).toBeInTheDocument();
    expect(screen.getByText('12,5 %').parentElement).toHaveTextContent('Descuento total 12,5 %');
  });

  it('shows the amounts without cents when they are zero and keeps them when they exist', async () => {
    useBudgets({ items: [budget({ limit: money('1020000.00'), reserved: money('0.00'), consumed: money('652800.50'), remaining: money('367199.50') })] });
    renderPage();

    expect((await screen.findAllByText('$ 1.020.000')).length).toBeGreaterThan(0);
    expect(screen.getAllByText('$ 652.800,50').length).toBeGreaterThan(0);
    expect(screen.queryByText(/,00/)).not.toBeInTheDocument();
  });

  it('does not paint the reserved total amber when nothing is reserved', async () => {
    useBudgets({ items: [budget({ reserved: money('0.00') })] });
    renderPage();

    const reserved = await screen.findByText('En ofertas aprobadas');
    const amount = reserved.previousElementSibling;
    expect(amount).toHaveTextContent(/^\$\s0$/);
    expect(amount).not.toHaveClass('text-warning-ink');
  });

  it('asks the API for the chosen period and sorts from the header', async () => {
    const seen = [];
    useBudgets({ seen });
    renderPage();
    await screen.findByText('Becas');

    expect(seen.at(-1).getAll('years')).toEqual(['2026']);

    await userEvent.click(screen.getByRole('button', { name: /^Saldo/ }));
    await waitFor(() => expect(seen.at(-1).get('sort')).toBe('remaining,asc'));
  });

  it('filters by line from the column header', async () => {
    const seen = [];
    useBudgets({ seen });
    renderPage();
    await screen.findByText('Becas');

    await userEvent.click(await screen.findByRole('button', { name: 'Filtrar por partida' }));
    await userEvent.click(await screen.findByRole('checkbox', { name: /Promociones de campañas/ }));
    await waitFor(() => expect(seen.at(-1).getAll('lines')).toEqual(['SCHOLARSHIPS']));
  });

  it('explains read-only mode and disables every write action', async () => {
    useBudgets({ manage: false });
    renderPage();

    await screen.findByText('Becas');
    expect(screen.getByText('Tu rol puede ver el presupuesto pero no cargarlo: los topes los carga Dirección.')).toBeInTheDocument();
    const create = screen.getByRole('button', { name: 'Cargar presupuesto' });
    expect(create).toHaveAttribute('aria-disabled', 'true');
    expect(create).toHaveAccessibleDescription('Los topes los carga Dirección.');
    await userEvent.click(create);
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    screen.getAllByRole('button', { name: /Editar tope/ }).forEach((button) => {
      expect(button).toBeDisabled();
      expect(button.parentElement).toHaveAccessibleDescription('Los topes los carga Dirección.');
    });
    expect(screen.getAllByRole('link', { name: /Ver movimientos de/ })).toHaveLength(2);
  });

  it('shows dashes instead of zeros in the totals while loading and when the list fails', async () => {
    server.use(
      http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['crm.read_budget'] })),
      http.get(`${API}/discount-budgets`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })),
      http.get(`${API}/discount-budgets/facets`, () => HttpResponse.json(facets)),
    );
    renderPage();

    expect(await screen.findByRole('button', { name: /Reintentar/ })).toBeInTheDocument();
    expect(screen.getAllByText('—').length).toBeGreaterThanOrEqual(4);
    expect(screen.queryByText(/^\$\s0(,00)?$/)).not.toBeInTheDocument();
    expect(screen.queryByText('0 partidas')).not.toBeInTheDocument();
  });

  it('returns the focus to the button that opened the dialog when it is cancelled', async () => {
    useBudgets();
    renderPage();

    const trigger = await screen.findByRole('button', { name: 'Editar tope de Promociones de campañas' });
    await userEvent.click(trigger);
    await userEvent.click(await screen.findByRole('button', { name: 'Cancelar' }));

    await waitFor(() => expect(trigger).toHaveFocus());
  });

  it('returns the focus to the load button when the dialog is closed with Escape', async () => {
    useBudgets({ items: [] });
    renderPage();

    const trigger = await screen.findByRole('button', { name: 'Cargar presupuesto' });
    await userEvent.click(trigger);
    await screen.findByRole('dialog');
    await userEvent.keyboard('{Escape}');

    await waitFor(() => expect(trigger).toHaveFocus());
  });

  it('shows an empty state that invites to load the first budget', async () => {
    useBudgets({ items: [] });
    renderPage();

    expect(await screen.findByText('Todavía no hay presupuestos cargados')).toBeInTheDocument();
    expect(screen.getByText('Cargá el tope anual de cada partida.')).toBeInTheDocument();
  });

  it('shows the no-access state when the API answers 403', async () => {
    server.use(
      http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['crm.read_budget'] })),
      http.get(`${API}/discount-budgets`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })),
      http.get(`${API}/discount-budgets/facets`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })),
    );
    renderPage();

    expect(await screen.findByText('No tenés acceso al CRM')).toBeInTheDocument();
  });

  it('shows an error state with retry when the list fails', async () => {
    server.use(
      http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['crm.read_budget'] })),
      http.get(`${API}/discount-budgets`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })),
      http.get(`${API}/discount-budgets/facets`, () => HttpResponse.json(facets)),
    );
    renderPage();

    expect(await screen.findByRole('button', { name: /Reintentar/ })).toBeInTheDocument();
  });

  it('creates a budget with the amount typed in Argentine format', async () => {
    useBudgets({ items: [] });
    const posted = [];
    server.use(
      http.post(`${API}/discount-budgets`, async ({ request }) => {
        posted.push(await request.json());
        return HttpResponse.json(matricula, { status: 201 });
      }),
    );
    renderPage();

    await userEvent.click(await screen.findByRole('button', { name: 'Cargar presupuesto' }));
    const dialog = await screen.findByRole('dialog');
    expect(within(dialog).getByRole('button', { name: 'Guardar' })).toBeDisabled();
    await userEvent.selectOptions(within(dialog).getByLabelText('Partida'), 'CAMPAIGNS');
    await userEvent.type(within(dialog).getByLabelText('Tope en pesos'), '900.000,50');
    await userEvent.click(within(dialog).getByRole('button', { name: 'Guardar' }));

    await waitFor(() => expect(posted).toEqual([{ line: 'CAMPAIGNS', year: 2026, limit: { amount: '900000.50', currency: 'ARS' } }]));
  });

  it('shows the reason when the period already has a budget for that line and year', async () => {
    useBudgets({ items: [] });
    server.use(
      http.post(`${API}/discount-budgets`, () => HttpResponse.json(errorBody('DISCOUNT_BUDGET_PERIOD_OVERLAP'), { status: 409 })),
    );
    renderPage();

    await userEvent.click(await screen.findByRole('button', { name: 'Cargar presupuesto' }));
    const dialog = await screen.findByRole('dialog');
    await userEvent.selectOptions(within(dialog).getByLabelText('Partida'), 'CAMPAIGNS');
    await userEvent.type(within(dialog).getByLabelText('Tope en pesos'), '1000');
    await userEvent.click(within(dialog).getByRole('button', { name: 'Guardar' }));

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Ya existe un presupuesto para esa partida y ese año.');
  });

  it('changes the limit sending the version it read', async () => {
    useBudgets();
    const sent = [];
    server.use(
      http.put(`${API}/discount-budgets/1`, async ({ request }) => {
        sent.push(await request.json());
        return HttpResponse.json(matricula);
      }),
    );
    renderPage();

    await userEvent.click(await screen.findByRole('button', { name: 'Editar tope de Promociones de campañas' }));
    const dialog = await screen.findByRole('dialog');
    const field = within(dialog).getByLabelText('Tope en pesos');
    await userEvent.clear(field);
    await userEvent.type(field, '1500000');
    await userEvent.click(within(dialog).getByRole('button', { name: 'Guardar' }));

    await waitFor(() => expect(sent).toEqual([{ limit: { amount: '1500000.00', currency: 'ARS' }, version: 3 }]));
  });

  it('warns about a stale budget and blocks saving until reloaded', async () => {
    useBudgets();
    server.use(
      http.put(`${API}/discount-budgets/1`, () => HttpResponse.json(errorBody('DISCOUNT_BUDGET_STALE'), { status: 409 })),
    );
    renderPage();

    await userEvent.click(await screen.findByRole('button', { name: 'Editar tope de Promociones de campañas' }));
    const dialog = await screen.findByRole('dialog');
    await userEvent.click(within(dialog).getByRole('button', { name: 'Guardar' }));

    expect(await within(dialog).findByText('Otra persona modificó este presupuesto.')).toBeInTheDocument();
    expect(within(dialog).getByRole('button', { name: 'Guardar' })).toBeDisabled();
    expect(within(dialog).getByRole('button', { name: 'Recargar datos' })).toBeInTheDocument();
  });
});
