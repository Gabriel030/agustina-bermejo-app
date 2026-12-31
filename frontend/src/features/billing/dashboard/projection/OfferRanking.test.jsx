import { cloneElement } from 'react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ProjectionTab } from './ProjectionTab';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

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

  it('given the forecast, when the tab loads, then the programs are ranked by projected income with their share', async () => {
    renderWithProviders(<ProjectionTab filters={FILTERS} />);

    await screen.findByRole('heading', { name: 'Qué más aporta' });
    await waitFor(() => expect(offerNames()).toEqual(['Tecnicatura en Programación', 'Logística y Transporte', 'Seguridad e Higiene']));
    const firstRow = within(rankingTable()).getAllByRole('row')[1];
    expect(within(firstRow).getAllByRole('cell')[4]).toHaveTextContent(/ %$/);
    expect(screen.getByText('Tocá una fila para ver su proyección mensual en el gráfico de arriba.')).toBeInTheDocument();
  });

  it('given the ranking, when switching to courses, then only the courses are listed', async () => {
    const user = userEvent.setup();
    renderWithProviders(<ProjectionTab filters={FILTERS} />);
    await waitFor(() => expect(offerNames()).toHaveLength(3));

    await user.click(screen.getByRole('button', { name: /Cursos/ }));

    await waitFor(() => expect(offerNames()).toEqual(['Inglés', 'Excel avanzado']));
  });

  it('given the ranking, when searching an offer, then only the matching offers remain', async () => {
    const user = userEvent.setup();
    renderWithProviders(<ProjectionTab filters={FILTERS} />);
    await waitFor(() => expect(offerNames()).toHaveLength(3));

    await user.type(screen.getByRole('searchbox', { name: 'Buscar carrera' }), 'logís');

    await waitFor(() => expect(offerNames()).toEqual(['Logística y Transporte']));
  });

  it('given an offer in the ranking, when it is chosen, then the main chart shows that offer until going back to the total', async () => {
    const user = userEvent.setup();
    const queries = [];
    server.events.on('request:start', ({ request }) => {
      if (request.url.includes('/billing/forecast')) queries.push(new URL(request.url).search);
    });
    renderWithProviders(<ProjectionTab filters={FILTERS} />);
    await waitFor(() => expect(offerNames()).toHaveLength(3));

    await user.click(within(rankingTable()).getByText('Logística y Transporte'));

    const back = await screen.findByRole('button', { name: 'Viendo: Logística y Transporte. Volver al total' });
    await waitFor(() => expect(queries.at(-1)).toContain('programId=14'));
    expect(await screen.findByLabelText(/^Ingresos por mes de Logística y Transporte/)).toBeInTheDocument();
    await user.click(back);
    expect(await screen.findByLabelText(/^Ingresos por mes: cobrado/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Volver al total/ })).not.toBeInTheDocument();
  });

  it('given the ranking, when it loads, then each row shows its students and the change against the previous months', async () => {
    renderWithProviders(<ProjectionTab filters={FILTERS} />);
    await waitFor(() => expect(offerNames()).toHaveLength(3));

    const [program, logistics] = within(rankingTable()).getAllByRole('row').slice(1);
    const programCells = within(program).getAllByRole('cell');
    expect(programCells[1]).toHaveTextContent('42');
    expect(programCells[2]).toHaveTextContent('40');
    expect(within(program).getByText(/▲/)).toBeInTheDocument();
    expect(within(logistics).getByText(/▼/)).toBeInTheDocument();
  });

  it('given an offer without history, when the courses are listed, then its change reads a dash', async () => {
    const user = userEvent.setup();
    renderWithProviders(<ProjectionTab filters={FILTERS} />);
    await waitFor(() => expect(offerNames()).toHaveLength(3));

    await user.click(screen.getByRole('button', { name: /Cursos/ }));

    await waitFor(() => expect(offerNames()).toEqual(['Inglés', 'Excel avanzado']));
    const excel = within(rankingTable()).getAllByRole('row')[2];
    expect(within(excel).getAllByRole('cell')[5]).toHaveTextContent('—');
  });
});
