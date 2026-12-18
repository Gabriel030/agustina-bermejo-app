import { afterEach, describe, expect, it, vi } from 'vitest';
import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { DataTable } from './DataTable';

const columns = [
  { id: 'name', header: 'Nombre', accessorFn: (row) => row.name, cell: ({ row }) => row.original.name, meta: { filterable: true, filterType: 'text', filterTitle: 'nombre' } },
  { id: 'cost', header: 'Costo', accessorFn: (row) => row.cost, cell: ({ row }) => row.original.cost, meta: { filterable: true, filterType: 'range', rangeKind: 'amount', filterTitle: 'costo', align: 'right' } },
  {
    id: 'status',
    header: 'Estado',
    accessorFn: (row) => row.status,
    enableSorting: false,
    cell: ({ row }) => row.original.status,
    meta: { filterable: true, filterTitle: 'estado', filterLabel: (value) => (value === 'A' ? 'Aprobada' : 'Solicitada') },
  },
];

const data = [
  { id: 1, name: 'Beta', cost: 300, status: 'A' },
  { id: 2, name: 'Alfa', cost: 100, status: 'S' },
];

const facets = {
  status: [
    { value: 'A', count: 5 },
    { value: 'S', count: 7 },
  ],
};

function renderServer(props = {}) {
  return render(
    <DataTable
      manual
      columns={columns}
      data={data}
      getRowId={(row) => String(row.id)}
      facets={facets}
      columnFilters={[]}
      sorting={[]}
      pagination={{ page: 1, totalPages: 5, totalCount: 34 }}
      onColumnFiltersChange={vi.fn()}
      onSortingChange={vi.fn()}
      onPageChange={vi.fn()}
      {...props}
    />,
  );
}

function stubMobile() {
  vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
}

afterEach(() => {
  vi.restoreAllMocks();
});

describe('DataTable in server mode', () => {
  it('renders the rows as given without filtering or sorting them locally', () => {
    renderServer({ columnFilters: [{ id: 'name', value: 'zzz' }], sorting: [{ id: 'name', desc: false }] });

    expect(screen.getAllByRole('row').slice(1).map((row) => within(row).getAllByRole('cell')[0].textContent)).toEqual(['Beta', 'Alfa']);
  });

  it('shows the range footer and the page from the server', () => {
    renderServer({ pagination: { page: 1, totalPages: 5, totalCount: 34, pageSize: 10 } });

    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 1–10 de 34');
    expect(screen.getByText('Página 1 de 5')).toBeInTheDocument();
  });

  it('infers the page size from the rows when the server does not send it', () => {
    renderServer({ data: Array.from({ length: 10 }, (_, index) => ({ id: index + 1, name: `N${index}`, cost: 1, status: 'A' })), pagination: { page: 2, totalPages: 4, totalCount: 34 } });

    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 11–20 de 34');
  });

  it('closes the range at the total on the last page', () => {
    renderServer({ data: data.concat(data).slice(0, 4), pagination: { page: 3, totalPages: 3, totalCount: 24, pageSize: 10 } });

    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 21–24 de 24');
  });

  it('infers the first row of the last page from the total', () => {
    renderServer({ data: data.concat(data).slice(0, 4), pagination: { page: 3, totalPages: 3, totalCount: 24 } });

    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 21–24 de 24');
  });

  it('keeps the range footer without a pager when everything fits in one page', () => {
    renderServer({ pagination: { page: 1, totalPages: 1, totalCount: 2 } });

    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 1–2 de 2');
    expect(screen.queryByRole('button', { name: /Siguiente/ })).not.toBeInTheDocument();
  });

  it('says it is updating instead of the range while fetching', () => {
    renderServer({ isFetching: true, pagination: { page: 1, totalPages: 5, totalCount: 34, pageSize: 10 } });

    expect(screen.getByRole('status')).toHaveTextContent('Actualizando…');
  });

  it('asks for the next page through onPageChange', async () => {
    const onPageChange = vi.fn();
    renderServer({ onPageChange });

    await userEvent.click(screen.getByRole('button', { name: /Siguiente/ }));

    expect(onPageChange).toHaveBeenCalledWith(2);
  });

  it('reports the new filter values and goes back to the first page', async () => {
    const onColumnFiltersChange = vi.fn();
    const onPageChange = vi.fn();
    const user = userEvent.setup();
    renderServer({ onColumnFiltersChange, onPageChange, pagination: { page: 3, totalPages: 5, totalCount: 34 } });

    await user.click(screen.getByRole('button', { name: 'Filtrar por estado' }));
    await user.click(screen.getByRole('checkbox', { name: /Solicitada/ }));

    expect(onColumnFiltersChange).toHaveBeenCalledWith([{ id: 'status', value: ['A'] }]);
    expect(onPageChange).toHaveBeenCalledWith(1);
  });

  it('draws the select options and counts from the facets', async () => {
    const user = userEvent.setup();
    renderServer();

    await user.click(screen.getByRole('button', { name: 'Filtrar por estado' }));

    expect(screen.getByRole('checkbox', { name: /Aprobada/ }).closest('label')).toHaveTextContent('5');
    expect(screen.getByRole('checkbox', { name: /Solicitada/ }).closest('label')).toHaveTextContent('7');
  });

  it('draws text and range filters on their headers', () => {
    renderServer();

    expect(screen.getByRole('button', { name: 'Filtrar por nombre' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Filtrar por costo' })).toBeInTheDocument();
  });

  it('keeps the filter of a column visible while it is active even if the facets are empty', () => {
    renderServer({ facets: {}, columnFilters: [{ id: 'status', value: ['A'] }] });

    expect(screen.getByRole('button', { name: 'Filtrar por estado (filtro activo)' })).toBeInTheDocument();
  });

  it('reports the sorting asc, then desc, then none', async () => {
    const onSortingChange = vi.fn();
    const user = userEvent.setup();
    const { rerender } = renderServer({ onSortingChange });
    const rerenderWith = (sorting) =>
      rerender(
        <DataTable manual columns={columns} data={data} getRowId={(row) => String(row.id)} facets={facets} columnFilters={[]} sorting={sorting} onColumnFiltersChange={vi.fn()} onSortingChange={onSortingChange} />,
      );

    await user.click(screen.getByRole('button', { name: /Costo/ }));
    expect(onSortingChange).toHaveBeenLastCalledWith([{ id: 'cost', desc: false }]);

    rerenderWith([{ id: 'cost', desc: false }]);
    await user.click(screen.getByRole('button', { name: /Costo/ }));
    expect(onSortingChange).toHaveBeenLastCalledWith([{ id: 'cost', desc: true }]);

    rerenderWith([{ id: 'cost', desc: true }]);
    await user.click(screen.getByRole('button', { name: /Costo/ }));
    expect(onSortingChange).toHaveBeenLastCalledWith([]);
  });

  it('marks the sorted header with aria-sort', () => {
    renderServer({ sorting: [{ id: 'cost', desc: true }] });

    expect(screen.getByRole('columnheader', { name: /Costo/ })).toHaveAttribute('aria-sort', 'descending');
  });

  it('keeps the headers and shows a busy skeleton only in the body while loading', () => {
    renderServer({ isLoading: true, data: undefined, columnFilters: [{ id: 'status', value: ['A'] }] });

    expect(screen.getByRole('columnheader', { name: /Nombre/ })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Filtrar por estado (filtro activo)' })).toBeInTheDocument();
    expect(screen.getAllByRole('rowgroup')[1]).toHaveAttribute('aria-busy', 'true');
    expect(screen.getByLabelText('Cargando')).toBeInTheDocument();
  });

  it('keeps the headers on error and offers retry and clearing the filters', async () => {
    const onRetry = vi.fn();
    const onColumnFiltersChange = vi.fn();
    const user = userEvent.setup();
    renderServer({ isError: true, data: undefined, onRetry, onColumnFiltersChange, columnFilters: [{ id: 'status', value: ['A'] }], errorMessage: 'No pudimos cargar las ofertas.' });

    expect(screen.getByRole('columnheader', { name: /Nombre/ })).toBeInTheDocument();
    expect(screen.getByText('No pudimos cargar las ofertas.')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Reintentar' }));
    await user.click(screen.getByRole('button', { name: 'Limpiar todos los filtros' }));

    expect(onRetry).toHaveBeenCalledTimes(1);
    expect(onColumnFiltersChange).toHaveBeenCalledWith([]);
  });

  it('shows the filtered empty state with its clear action and keeps the headers', async () => {
    const onColumnFiltersChange = vi.fn();
    renderServer({ data: [], onColumnFiltersChange, columnFilters: [{ id: 'name', value: 'zzz' }], pagination: { page: 1, totalPages: 1, totalCount: 0 } });

    expect(screen.getByRole('columnheader', { name: /Nombre/ })).toBeInTheDocument();
    expect(screen.getByText('Ningún resultado con estos filtros')).toBeInTheDocument();

    await userEvent.click(screen.getByRole('button', { name: 'Limpiar todos los filtros' }));

    expect(onColumnFiltersChange).toHaveBeenCalledWith([]);
  });

  it('shows the custom empty state when there are no filters', () => {
    renderServer({ data: [], emptyState: <p>Todavía no hay ofertas</p>, pagination: { page: 1, totalPages: 1, totalCount: 0 } });

    expect(screen.getByText('Todavía no hay ofertas')).toBeInTheDocument();
  });

  it('dims the body and announces the refresh while fetching with data on screen', () => {
    renderServer({ isFetching: true });

    expect(screen.getByRole('status')).toHaveTextContent('Actualizando…');
    expect(screen.getAllByRole('rowgroup')[1]).toHaveAttribute('aria-busy', 'true');
  });

  describe('on mobile', () => {
    it('replaces the inline filters with a single Ordenar y filtrar button that counts the active filters', () => {
      stubMobile();
      renderServer({ columnFilters: [{ id: 'status', value: ['A'] }, { id: 'name', value: 'be' }] });

      expect(screen.getByRole('button', { name: 'Ordenar y filtrar (2)' })).toBeInTheDocument();
      expect(screen.queryByRole('button', { name: /^Filtrar por/ })).not.toBeInTheDocument();
    });

    it('opens a panel with the sort selector, a filter per column and the result count', async () => {
      stubMobile();
      const user = userEvent.setup();
      renderServer();

      await user.click(screen.getByRole('button', { name: 'Ordenar y filtrar' }));

      const panel = await screen.findByRole('dialog');

      expect(within(panel).getByRole('combobox', { name: 'Ordenar por' })).toBeInTheDocument();
      expect(within(panel).getByRole('searchbox', { name: 'Buscar en nombre' })).toBeInTheDocument();
      expect(within(panel).getByLabelText('costo: desde')).toBeInTheDocument();
      expect(within(panel).getByRole('checkbox', { name: /Aprobada/ })).toBeInTheDocument();
      expect(within(panel).getByRole('button', { name: 'Ver 34 resultados' })).toBeInTheDocument();
    });

    it('clears every filter from the panel', async () => {
      stubMobile();
      const onColumnFiltersChange = vi.fn();
      const user = userEvent.setup();
      renderServer({ onColumnFiltersChange, columnFilters: [{ id: 'status', value: ['A'] }] });

      await user.click(screen.getByRole('button', { name: 'Ordenar y filtrar (1)' }));
      await user.click(await screen.findByRole('button', { name: 'Limpiar todos' }));

      expect(onColumnFiltersChange).toHaveBeenCalledWith([]);
    });

    it('keeps the filter button while loading', () => {
      stubMobile();
      renderServer({ isLoading: true, data: undefined });

      expect(screen.getByRole('button', { name: 'Ordenar y filtrar' })).toBeInTheDocument();
      expect(screen.getByLabelText('Cargando')).toBeInTheDocument();
    });
  });
});

describe('DataTable client mode with typed filters', () => {
  it('filters rows by a text column without server mode', async () => {
    const user = userEvent.setup();
    render(<DataTable columns={columns} data={data} getRowId={(row) => String(row.id)} />);

    await user.click(screen.getByRole('button', { name: 'Filtrar por nombre' }));
    await user.type(screen.getByRole('searchbox', { name: 'Buscar en nombre' }), 'alf');

    expect(await screen.findByText('Alfa')).toBeInTheDocument();
    await vi.waitFor(() => expect(screen.queryByText('Beta')).not.toBeInTheDocument());
  });
});
