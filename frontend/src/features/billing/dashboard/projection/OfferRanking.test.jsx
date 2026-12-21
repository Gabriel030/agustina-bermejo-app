import { cloneElement } from 'react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ProjectionTab } from './ProjectionTab';

vi.mock('recharts', async (importOriginal) => {
  const original = await importOriginal();
  return { ...original, ResponsiveContainer: ({ children }) => cloneElement(children, { width: 640, height: 260 }) };
});

const FILTERS = { currency: 'ARS', currencyPending: false };

function rankingTable() {
  return screen.getByRole('table', { name: 'Qué más aporta' });
}

function offerNames() {
  return within(rankingTable())
    .getAllByRole('row')
    .slice(1)
    .map((row) => within(row).getAllByRole('cell')[0].textContent);
}

describe('OfferRanking', () => {
  afterEach(() => {
    server.events.removeAllListeners();
  });

  it('given the forecast, when the tab loads, then the offers are ranked by projected income with their share and type', async () => {
    renderWithProviders(<ProjectionTab filters={FILTERS} />);

    await screen.findByRole('heading', { name: 'Qué más aporta' });
    const names = await waitFor(() => {
      const current = offerNames();
      expect(current).toHaveLength(5);
      return current;
    });
    expect(names[0]).toContain('Tecnicatura en Programación');
    expect(names[4]).toContain('Excel avanzado');
    const firstRow = within(rankingTable()).getAllByRole('row')[1];
    expect(within(firstRow).getByText('Carrera')).toBeInTheDocument();
    expect(within(firstRow).getByText(/ %$/)).toBeInTheDocument();
  });

  it('given the ranking, when searching an offer, then only the matching offers remain', async () => {
    const user = userEvent.setup();
    renderWithProviders(<ProjectionTab filters={FILTERS} />);
    await waitFor(() => expect(offerNames()).toHaveLength(5));

    await user.type(screen.getByRole('searchbox', { name: 'Buscar carrera o curso' }), 'ingl');

    await waitFor(() => expect(offerNames()).toEqual(['Inglés']));
  });

  it('given an offer in the ranking, when it is opened, then its detail asks for the forecast of that offer only', async () => {
    const user = userEvent.setup();
    const queries = [];
    server.events.on('request:start', ({ request }) => {
      if (request.url.includes('/billing/forecast')) queries.push(new URL(request.url).search);
    });
    renderWithProviders(<ProjectionTab filters={FILTERS} />);
    await waitFor(() => expect(offerNames()).toHaveLength(5));

    await user.click(within(rankingTable()).getByText('Logística y Transporte'));

    const sheet = await screen.findByRole('dialog', { name: 'Logística y Transporte' });
    expect(within(sheet).getByText('Carrera')).toBeInTheDocument();
    await waitFor(() => expect(queries.some((query) => query.includes('programId=14'))).toBe(true));
    expect(await within(sheet).findByRole('heading', { name: 'Ingresos por mes' })).toBeInTheDocument();
  });
});
