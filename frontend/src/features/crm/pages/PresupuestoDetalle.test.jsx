import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { PresupuestoDetalle } from '@/features/crm/pages/PresupuestoDetalle';

vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));

const API = 'http://localhost:8080';
const money = (amount) => ({ amount, currency: 'ARS' });

const budget = {
  id: 2,
  category: 'SCHOLARSHIP_INSTALLMENTS',
  year: 2026,
  quarter: 4,
  periodStart: '2026-10-01',
  periodEnd: '2026-12-31',
  limit: money('4800000.00'),
  reserved: money('1200000.00'),
  consumed: money('3600000.00'),
  exceeded: money('450000.00'),
  remaining: money('0.00'),
  version: 5,
  createdByPersonId: 7,
  createdByName: 'Paz, Lucía',
  createdAt: '2026-10-01T10:00:00Z',
};

const entry = {
  id: 90,
  type: 'RESERVATION',
  exception: false,
  amount: money('540000.00'),
  reason: 'Oferta aprobada para Lautaro Medina',
  createdByPersonId: 7,
  createdByName: 'Paz, Lucía',
  createdAt: '2026-11-20T12:30:00Z',
};

const exceptionEntry = { ...entry, id: 91, type: 'CONSUMPTION', exception: true, amount: money('450000.00'), reason: 'Excepción autorizada por Dirección' };

const entryFacets = {
  total: 2,
  type: [
    { value: 'RESERVATION', count: 1 },
    { value: 'CONSUMPTION', count: 1 },
  ],
  exception: [
    { value: false, count: 1 },
    { value: true, count: 1 },
  ],
};

function useDetail({ manage = true, items = [entry, exceptionEntry], seen = [] } = {}) {
  server.use(
    http.get(`${API}/me/permissions`, () =>
      HttpResponse.json({ permissionCodes: manage ? ['crm.read_budget', 'crm.manage_budget'] : ['crm.read_budget'] }),
    ),
    http.get(`${API}/discount-budgets/2`, () => HttpResponse.json(budget)),
    http.get(`${API}/discount-budgets/2/entries`, ({ request }) => {
      seen.push(new URL(request.url).searchParams);
      return HttpResponse.json({ items, page: 0, size: 20, totalElements: items.length });
    }),
    http.get(`${API}/discount-budgets/2/entries/facets`, () => HttpResponse.json(entryFacets)),
  );
}

function renderPage(route = '/director/crm/presupuesto/2') {
  return renderWithProviders(
    <Routes>
      <Route path="/director/crm/presupuesto/:budgetId" element={<PresupuestoDetalle />} />
    </Routes>,
    { route },
  );
}

describe('PresupuestoDetalle', () => {
  it('shows the budget summary and its movements', async () => {
    useDetail();
    renderPage();

    expect(await screen.findByRole('heading', { name: /Cuotas \(beca\) · Oct a dic 2026/ })).toBeInTheDocument();
    const table = await screen.findByRole('table');
    expect(await within(table).findByText('Oferta aprobada para Lautaro Medina')).toBeInTheDocument();
    expect(within(table).getByText('Reserva')).toBeInTheDocument();
    expect(within(table).getAllByText('Por excepción').length).toBeGreaterThan(0);
    expect(screen.getByText(/Por excepción, fuera del tope/)).toBeInTheDocument();
  });

  it('turns the single remaining exception choice into a boolean parameter', async () => {
    const seen = [];
    useDetail({ seen });
    renderPage();
    await screen.findByText('Oferta aprobada para Lautaro Medina');

    await userEvent.click(await screen.findByRole('button', { name: 'Filtrar por excepción' }));
    await userEvent.click(await screen.findByRole('checkbox', { name: /Por excepción/ }));
    await waitFor(() => expect(seen.at(-1).get('exception')).toBe('false'));
  });

  it('sorts the movements from the header', async () => {
    const seen = [];
    useDetail({ seen });
    renderPage();
    await screen.findByText('Oferta aprobada para Lautaro Medina');

    await userEvent.click(screen.getByRole('button', { name: /^Monto/ }));
    await waitFor(() => expect(seen.at(-1).get('sort')).toBe('amount,asc'));
  });

  it('disables the limit edition for who cannot manage budgets', async () => {
    useDetail({ manage: false });
    renderPage();

    await screen.findByText('Oferta aprobada para Lautaro Medina');
    const edit = screen.getByRole('button', { name: 'Editar tope' });
    expect(edit).toBeDisabled();
    expect(edit.parentElement).toHaveAccessibleDescription('Los topes los carga Dirección.');
    expect(screen.getByText(/Tu rol puede ver este presupuesto pero no modificarlo/)).toBeInTheDocument();
  });

  it('shows an empty state when the budget has no movements yet', async () => {
    useDetail({ items: [] });
    renderPage();

    expect(await screen.findByText('Todavía no hay movimientos')).toBeInTheDocument();
  });

  it('says the budget was not found when the API answers 404', async () => {
    server.use(
      http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['crm.read_budget'] })),
      http.get(`${API}/discount-budgets/2`, () => HttpResponse.json(errorBody('DISCOUNT_BUDGET_NOT_FOUND'), { status: 404 })),
      http.get(`${API}/discount-budgets/2/entries`, () => HttpResponse.json(errorBody('DISCOUNT_BUDGET_NOT_FOUND'), { status: 404 })),
      http.get(`${API}/discount-budgets/2/entries/facets`, () => HttpResponse.json(errorBody('DISCOUNT_BUDGET_NOT_FOUND'), { status: 404 })),
    );
    renderPage();

    expect(await screen.findByText('No encontramos este presupuesto')).toBeInTheDocument();
  });

  it('shows the no-access state when the API answers 403', async () => {
    server.use(
      http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['crm.read_budget'] })),
      http.get(`${API}/discount-budgets/2`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })),
      http.get(`${API}/discount-budgets/2/entries`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })),
      http.get(`${API}/discount-budgets/2/entries/facets`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })),
    );
    renderPage();

    expect(await screen.findByText('No tenés acceso al CRM')).toBeInTheDocument();
  });
});
