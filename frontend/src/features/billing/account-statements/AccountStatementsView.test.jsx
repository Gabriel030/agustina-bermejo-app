import { describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { axe } from '@/test/axe';
import { errorBody } from '@/test/fixtures/errors';
import { accountStatementFixture, accountStatementsPageFixture, accountStatementsSummaryFixture } from '@/test/fixtures/accountStatements';
import { AccountStatementsView } from './AccountStatementsView';

const API = 'http://localhost:8080';

const BLOCKED = accountStatementFixture({
  studentId: 11,
  fullName: 'Cabral, Romina',
  file: 'L-0412',
  careerName: 'Logística y Transporte',
  overdueInstallments: 3,
  overdueDebt: { amount: '186000.00', currency: 'ARS' },
  lastPaymentDate: '2026-06-12',
  standing: 'BLOCKED',
});
const OVERDUE = accountStatementFixture({
  studentId: 12,
  fullName: 'Ortiz, Micaela',
  file: 'S-0208',
  careerName: 'Seguridad e Higiene',
  overdueInstallments: 1,
  overdueDebt: { amount: '62000.50', currency: 'ARS' },
  lastPaymentDate: null,
  standing: 'OVERDUE',
});
const UP_TO_DATE = accountStatementFixture({ studentId: 13, fullName: 'Olivera, Martín', file: 'L-0398', careerName: 'Logística y Transporte' });

const COUNTS = { all: 55, blocked: 2, overdue: 6, upToDate: 49 };

function useStatements(items = [BLOCKED, OVERDUE, UP_TO_DATE], overrides = {}) {
  const requests = [];
  server.use(
    http.get(`${API}/billing/account-statements/summary`, () => HttpResponse.json(accountStatementsSummaryFixture())),
    http.get(`${API}/billing/account-statements`, ({ request }) => {
      requests.push(new URL(request.url).searchParams);
      return HttpResponse.json(accountStatementsPageFixture(items, { totalElements: 55, counts: COUNTS, ...overrides }));
    }),
  );
  return requests;
}

function renderView(route = '/administrativo/facturacion') {
  return renderWithProviders(<AccountStatementsView />, { route });
}

describe('AccountStatementsView', () => {
  it('shows the four summary cards with money without cents and a link to the receipts tab', async () => {
    useStatements();
    renderView();

    expect(await screen.findByText('$ 1.176.000')).toBeInTheDocument();
    expect(screen.getByText('38 pagos · dic 2026')).toBeInTheDocument();
    expect(screen.getByText('$ 1.517.644')).toBeInTheDocument();
    expect(screen.getByText('6 alumnos con cuota vencida')).toBeInTheDocument();
    expect(screen.getByText('No pueden anotarse a materias')).toBeInTheDocument();
    expect(screen.getByText('Emisión de diciembre')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /Comprobantes emitidos/ })).toHaveAttribute('href', '/administrativo/facturacion?tab=comprobantes');
    expect(screen.getByRole('button', { name: 'Qué significa bloqueado por deuda' })).toBeInTheDocument();
  });

  it('keeps the table usable when the summary cannot be loaded', async () => {
    useStatements();
    server.use(http.get(`${API}/billing/account-statements/summary`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderView();

    expect(await screen.findByText('Cabral, Romina')).toBeInTheDocument();
    expect(screen.getAllByText('No pudimos cargar este dato')).toHaveLength(4);
  });

  it('lists every student with legajo, career, overdue installments, debt, last payment and status', async () => {
    useStatements();
    renderView();

    const row = (await screen.findByText('Cabral, Romina')).closest('tr');
    expect(within(row).getByText('Legajo L-0412')).toBeInTheDocument();
    expect(within(row).getByText('Logística y Transporte')).toBeInTheDocument();
    expect(within(row).getByText('3')).toBeInTheDocument();
    expect(within(row).getByText('$ 186.000')).toBeInTheDocument();
    expect(within(row).getByText('12/06/2026')).toBeInTheDocument();
    expect(within(row).getByText('Bloqueado por deuda')).toBeInTheDocument();
    const overdueRow = screen.getByText('Ortiz, Micaela').closest('tr');
    expect(within(overdueRow).getByText('$ 62.000,50')).toBeInTheDocument();
    expect(within(overdueRow).getByText('Sin pagos')).toBeInTheDocument();
    expect(within(overdueRow).getByText('Con cuota vencida')).toBeInTheDocument();
    const upToDateRow = screen.getByText('Olivera, Martín').closest('tr');
    expect(within(upToDateRow).getByText('$ 0')).toBeInTheDocument();
    expect(within(upToDateRow).getByText('Al día')).toBeInTheDocument();
  });

  it('opens the student account from the name link', async () => {
    useStatements();
    renderView();

    const link = await screen.findByRole('link', { name: 'Cabral, Romina' });

    expect(link).toHaveAttribute('href', '/administrativo/facturacion?alumno=11');
  });

  it('shows the counters of the segmented filter and the range of the page', async () => {
    useStatements();
    renderView();

    const group = await screen.findByRole('group', { name: 'Filtrar por estado' });
    await screen.findByText('Cabral, Romina');
    expect(within(group).getByRole('button', { name: /Todos/ })).toHaveTextContent('55');
    expect(within(group).getByRole('button', { name: /Bloqueados/ })).toHaveTextContent('2');
    expect(within(group).getByRole('button', { name: /Con cuota vencida/ })).toHaveTextContent('6');
    expect(within(group).getByRole('button', { name: /Al día/ })).toHaveTextContent('49');
    expect(within(group).getByRole('button', { name: /Todos/ })).toHaveAttribute('aria-pressed', 'true');
    expect(await screen.findByText('Mostrando 1–3 de 55')).toBeInTheDocument();
  });

  it('filters by status on the server when a segment is pressed', async () => {
    const user = userEvent.setup();
    const requests = useStatements();
    renderView();
    await screen.findByText('Cabral, Romina');

    await user.click(screen.getByRole('button', { name: /Bloqueados/ }));

    await vi.waitFor(() => expect(requests.at(-1).get('status')).toBe('BLOCKED'));
    expect(screen.getByRole('button', { name: /Bloqueados/ })).toHaveAttribute('aria-pressed', 'true');
  });

  it('opens already filtered when the url carries the status', async () => {
    const requests = useStatements();
    renderView('/administrativo/facturacion?estado=con-cuota-vencida');

    await screen.findByText('Cabral, Romina');

    expect(requests.at(-1).get('status')).toBe('OVERDUE');
    expect(screen.getByRole('button', { name: /Con cuota vencida/ })).toHaveAttribute('aria-pressed', 'true');
  });

  it('sorts on the server from the column header', async () => {
    const user = userEvent.setup();
    const requests = useStatements();
    renderView();
    await screen.findByText('Cabral, Romina');

    await user.click(screen.getByRole('button', { name: /Deuda/ }));

    await vi.waitFor(() => expect(requests.at(-1).get('sortBy')).toBe('DEBT'));
    expect(requests.at(-1).get('sortDir')).toBe('ASC');
  });

  it('goes back to the first page when the sorting changes', async () => {
    const user = userEvent.setup();
    const requests = useStatements();
    renderView();
    await screen.findByText('Cabral, Romina');
    await user.click(screen.getByRole('button', { name: /Siguiente/ }));
    await vi.waitFor(() => expect(requests.at(-1).get('page')).toBe('1'));

    await user.click(screen.getByRole('button', { name: /Deuda/ }));

    await vi.waitFor(() => expect(requests.at(-1).get('sortBy')).toBe('DEBT'));
    expect(requests.at(-1).get('page')).toBe('0');
  });

  it('searches on the server by name, DNI or legajo and goes back to the first page', async () => {
    const user = userEvent.setup();
    const requests = useStatements();
    renderView();
    await screen.findByText('Cabral, Romina');

    await user.type(screen.getByRole('searchbox', { name: 'Buscar alumno por nombre o DNI' }), 'L-0412');

    await vi.waitFor(() => expect(requests.at(-1).get('search')).toBe('L-0412'));
    expect(requests.at(-1).get('page')).toBe('0');
  });

  it('asks for the next page with the standard pager', async () => {
    const user = userEvent.setup();
    const requests = useStatements(Array.from({ length: 10 }, (_, index) => accountStatementFixture({ studentId: 100 + index, fullName: `Alumno ${index}, Test` })));
    renderView();
    expect(await screen.findByText('Mostrando 1–10 de 55')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /Siguiente/ }));

    await vi.waitFor(() => expect(requests.at(-1).get('page')).toBe('1'));
    expect(requests.at(-1).get('size')).toBe('10');
  });

  it('explains an empty search and clears the filters', async () => {
    const user = userEvent.setup();
    useStatements([], { totalElements: 0, counts: { all: 0, blocked: 0, overdue: 0, upToDate: 0 } });
    renderView('/administrativo/facturacion?estado=bloqueados');

    expect(await screen.findByText('Ningún alumno coincide con la búsqueda')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Limpiar filtros' }));

    expect(screen.getByRole('button', { name: /Todos/ })).toHaveAttribute('aria-pressed', 'true');
  });

  it('tells there are no students when nothing is filtered', async () => {
    useStatements([], { totalElements: 0, counts: { all: 0, blocked: 0, overdue: 0, upToDate: 0 } });
    renderView();

    expect(await screen.findByText('Todavía no hay alumnos con estado de cuenta')).toBeInTheDocument();
  });

  it('shows a retryable error when the list fails', async () => {
    const user = userEvent.setup();
    server.use(
      http.get(`${API}/billing/account-statements/summary`, () => HttpResponse.json(accountStatementsSummaryFixture())),
      http.get(`${API}/billing/account-statements`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })),
    );
    renderView();

    expect(await screen.findByText('No pudimos cargar los estados de cuenta')).toBeInTheDocument();
    server.use(http.get(`${API}/billing/account-statements`, () => HttpResponse.json(accountStatementsPageFixture([UP_TO_DATE]))));
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Olivera, Martín')).toBeInTheDocument();
  });

  it('has no axe violations', async () => {
    useStatements();
    const { container } = renderView();
    await screen.findByText('Cabral, Romina');

    expect(await axe(container)).toHaveNoViolations();
  });
});
