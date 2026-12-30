import { afterEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { DataTable } from './DataTable';

const columns = [
  { id: 'name', header: 'Nombre', accessorFn: (row) => row.name, cell: ({ row }) => row.original.name },
  {
    id: 'status',
    header: 'Estado',
    accessorFn: (row) => row.status,
    enableSorting: false,
    cell: ({ row }) => row.original.statusLabel,
    meta: { filterable: true, filterTitle: 'estado', filterLabel: (value) => (value === 'A' ? 'Activo' : 'Baja') },
  },
];

const data = [
  { id: 1, name: 'Beta', status: 'A', statusLabel: 'Activo' },
  { id: 2, name: 'Alfa', status: 'B', statusLabel: 'Baja' },
  { id: 3, name: 'Gamma', status: 'A', statusLabel: 'Activo' },
];

function bodyNames() {
  return screen.getAllByRole('row').slice(1).map((row) => within(row).getAllByRole('cell')[0].textContent);
}

function stubElementWidths({ scrollWidth, clientWidth }) {
  vi.spyOn(Element.prototype, 'scrollWidth', 'get').mockReturnValue(scrollWidth);
  vi.spyOn(Element.prototype, 'clientWidth', 'get').mockReturnValue(clientWidth);
}

function renderTable(props = {}) {
  return render(<DataTable columns={columns} data={data} getRowId={(row) => String(row.id)} {...props} />);
}

afterEach(() => {
  vi.restoreAllMocks();
});

function manyRows(count) {
  return Array.from({ length: count }, (_, index) => ({ id: index + 1, name: `Fila ${index + 1}`, status: 'A', statusLabel: 'Activo' }));
}

describe('DataTable client pagination footer', () => {
  it('shows the range inside the table footer and moves it with the page', async () => {
    const user = userEvent.setup();
    renderTable({ data: manyRows(60), pageSize: 25 });

    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 1–25 de 60');
    expect(bodyNames()).toHaveLength(25);

    await user.click(screen.getByRole('button', { name: /Siguiente/ }));
    await user.click(screen.getByRole('button', { name: /Siguiente/ }));

    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 51–60 de 60');
    expect(bodyNames()).toHaveLength(10);
  });

  it('counts only the filtered rows in the footer total', () => {
    renderTable({ data: [...manyRows(40), { id: 99, name: 'Baja', status: 'B', statusLabel: 'Baja' }], pageSize: 25, columnFilters: undefined });

    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 1–25 de 41');
  });

  it('always draws the range footer and no pager when the rows fit in one page', () => {
    renderTable({ data: manyRows(7), pageSize: 25 });

    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 1–7 de 7');
    expect(screen.queryByRole('button', { name: /Siguiente/ })).not.toBeInTheDocument();
  });

  it('paginates ten rows per page by default', () => {
    renderTable({ data: manyRows(23) });

    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 1–10 de 23');
    expect(screen.getByText('Página 1 de 3')).toBeInTheDocument();
  });
});

describe('DataTable', () => {
  it('renders one row per item', () => {
    renderTable();

    expect(bodyNames()).toEqual(['Beta', 'Alfa', 'Gamma']);
  });

  it('names the table with a screen reader only caption when one is given', () => {
    render(<DataTable columns={columns} data={data} getRowId={(row) => String(row.id)} caption="Personas" />);

    expect(screen.getByRole('table', { name: 'Personas' })).toBeInTheDocument();
  });

  it('renders no caption when none is given', () => {
    render(<DataTable columns={columns} data={data} getRowId={(row) => String(row.id)} />);

    expect(screen.getByRole('table').querySelector('caption')).toBeNull();
  });

  it('sorts by a sortable column when its header is clicked', async () => {
    const user = userEvent.setup();
    renderTable();

    await user.click(screen.getByRole('button', { name: /Nombre/ }));

    expect(bodyNames()).toEqual(['Alfa', 'Beta', 'Gamma']);
    await user.click(screen.getByRole('button', { name: /Nombre/ }));
    expect(bodyNames()).toEqual(['Gamma', 'Beta', 'Alfa']);
  });

  it('filters by the values present in the data with an Excel style column filter', async () => {
    const user = userEvent.setup();
    renderTable();

    await user.click(screen.getByRole('button', { name: 'Filtrar por estado' }));
    expect(screen.getByRole('checkbox', { name: /Activo/ })).toBeChecked();
    expect(screen.getByRole('checkbox', { name: /Baja/ })).toBeChecked();
    await user.click(screen.getByRole('checkbox', { name: /Baja/ }));

    expect(bodyNames()).toEqual(['Beta', 'Gamma']);
  });

  it('offers fixed filter options even when the data holds a single value', async () => {
    const user = userEvent.setup();
    const fixedColumns = [
      columns[0],
      { ...columns[1], meta: { filterable: true, filterTitle: 'estado', filterOptions: [{ value: 'A', label: 'Activo' }, { value: 'B', label: 'Baja' }] } },
    ];
    render(<DataTable columns={fixedColumns} data={[data[0]]} getRowId={(row) => String(row.id)} />);

    await user.click(screen.getByRole('button', { name: 'Filtrar por estado' }));

    expect(screen.getByRole('checkbox', { name: /Activo/ })).toBeInTheDocument();
    expect(screen.getByRole('checkbox', { name: /Baja/ })).toBeInTheDocument();
  });

  it('shows a distinct empty state when filters leave no rows and clears them', async () => {
    const user = userEvent.setup();
    renderTable();

    await user.click(screen.getByRole('button', { name: 'Filtrar por estado' }));
    await user.click(screen.getByRole('checkbox', { name: 'Seleccionar todo' }));

    expect(screen.getByText('Ningún resultado con estos filtros')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Limpiar filtros' }));
    expect(bodyNames()).toHaveLength(3);
  });

  it('shows the provided empty state when there is no data', () => {
    renderTable({ data: [], emptyState: <p>Nada por acá</p> });

    expect(screen.getByText('Nada por acá')).toBeInTheDocument();
  });

  it('shows a loading placeholder', () => {
    renderTable({ isLoading: true });

    expect(screen.getByLabelText('Cargando')).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
  });

  it('shows the error with a retry action', async () => {
    const onRetry = vi.fn();
    const user = userEvent.setup();
    renderTable({ isError: true, onRetry, errorMessage: 'No pudimos cargar' });

    expect(screen.getByText('No pudimos cargar')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(onRetry).toHaveBeenCalledTimes(1);
  });

  it('expands a row to show its detail', async () => {
    const user = userEvent.setup();
    renderTable({ renderExpanded: (row) => <p>Detalle de {row.original.name}</p>, expandLabel: 'Ver partes' });

    expect(screen.queryByText('Detalle de Beta')).not.toBeInTheDocument();
    await user.click(screen.getAllByRole('button', { name: 'Ver partes' })[0]);

    expect(screen.getByText('Detalle de Beta')).toBeInTheDocument();
  });

  it('expands a row when its cell is clicked and expandOnRowClick is set', async () => {
    const user = userEvent.setup();
    renderTable({ renderExpanded: (row) => <p>Detalle de {row.original.name}</p>, expandOnRowClick: true });

    await user.click(screen.getByText('Beta'));

    expect(screen.getByText('Detalle de Beta')).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: 'Ver detalle' })[0]).toHaveAttribute('aria-expanded', 'true');
  });

  it('does not expand on row click without expandOnRowClick', async () => {
    const user = userEvent.setup();
    renderTable({ renderExpanded: (row) => <p>Detalle de {row.original.name}</p> });

    await user.click(screen.getByText('Beta'));

    expect(screen.queryByText('Detalle de Beta')).not.toBeInTheDocument();
  });

  it('keeps clicks inside the expanded detail from collapsing the row on mobile', async () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    const user = userEvent.setup();
    renderTable({ renderExpanded: (row) => <p>Detalle de {row.original.name}</p>, expandOnRowClick: true });

    await user.click(screen.getByText('Beta'));
    await user.click(screen.getByText('Detalle de Beta'));

    expect(screen.getByText('Detalle de Beta')).toBeInTheDocument();
  });

  it('names each expand button with expandLabel when it is a function', () => {
    renderTable({ renderExpanded: () => <p>Detalle</p>, expandLabel: (item) => `Ver detalle: ${item.name}` });

    expect(screen.getByRole('button', { name: 'Ver detalle: Beta' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Ver detalle: Gamma' })).toBeInTheDocument();
  });

  it('renders cards instead of a table on mobile', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    renderTable();

    expect(screen.queryByRole('table')).not.toBeInTheDocument();
    expect(screen.getByText('Gamma')).toBeInTheDocument();
    expect(screen.getAllByText('Nombre')).toHaveLength(3);
  });

  it('renders mobile rows flat, separated by lines inside a single frame', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    renderTable({ caption: 'Lista' });

    const frame = screen.getByRole('group', { name: 'Lista' });
    const rows = screen.getAllByText('Gamma').map((node) => node.closest('div[class*="border-b"]'));
    expect(rows[0]).not.toBeNull();
    expect(rows[0].className).toContain('border-b');
    expect(rows[0].className).toContain('last:border-b-0');
    expect(rows[0].className).not.toMatch(/\brounded-control\b/);
    expect(frame).toContainElement(rows[0]);
  });

  it('keeps the table with horizontal scroll on mobile when the layout is scroll', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    renderTable({ mobileLayout: 'scroll' });

    expect(screen.getByRole('table')).toBeInTheDocument();
  });

  it('shows the card title column first and without a label on mobile', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    const titled = [{ ...columns[0], meta: { cardTitle: true } }, columns[1]];
    renderTable({ columns: titled });

    expect(screen.getByText('Gamma')).toBeInTheDocument();
    expect(screen.queryByText('Nombre')).not.toBeInTheDocument();
    expect(screen.getAllByText('Estado')).toHaveLength(3);
  });

  it('keeps sorting and filtering reachable on mobile cards', async () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    const user = userEvent.setup();
    renderTable();

    await user.click(screen.getByRole('button', { name: 'Ordenar y filtrar' }));
    const panel = await screen.findByRole('dialog');
    expect(within(panel).getByRole('combobox', { name: 'Ordenar por' })).toBeInTheDocument();
    await user.click(within(panel).getByRole('checkbox', { name: /Baja/ }));

    expect(screen.queryByText('Alfa')).not.toBeInTheDocument();
    expect(screen.getByText('Beta')).toBeInTheDocument();
  });

  it('places the sort and filter button outside the card frame aligned to the right on mobile', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    renderTable();

    const button = screen.getByRole('button', { name: 'Ordenar y filtrar' });
    const frame = screen.getByText('Alfa').closest('.rounded-card');

    expect(button).toHaveClass('self-end');
    expect(frame).not.toContainElement(button);
    expect(button.parentElement).toBe(frame.parentElement);
  });

  it('raises the sort and filter button and the expand toggle to a 44px touch target on mobile', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    renderTable({ renderExpanded: () => <p>Detalle</p>, expandLabel: 'Ver partes' });

    expect(screen.getByRole('button', { name: 'Ordenar y filtrar' })).toHaveClass('min-h-11');
    expect(screen.getAllByRole('button', { name: 'Ver partes' })[0]).toHaveClass('max-md:size-11');
  });

  it('renders header-less columns as a full width footer of the card', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    const withAction = [...columns, { id: 'action', header: '', enableSorting: false, cell: () => <a href="/x">Abrir</a> }];
    renderTable({ columns: withAction });

    expect(screen.getAllByRole('link', { name: 'Abrir' })[0].closest('.border-t')).not.toBeNull();
  });

  it('puts the expand chevron in the same row as the card actions on mobile', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    const withAction = [...columns, { id: 'action', header: '', enableSorting: false, cell: () => <a href="/x">Abrir</a> }];
    renderTable({ columns: withAction, renderExpanded: () => <p>Detalle</p>, expandLabel: 'Ver partes' });

    const footer = screen.getAllByRole('link', { name: 'Abrir' })[0].closest('.border-t');
    expect(within(footer).getByRole('button', { name: 'Ver partes' })).toBeInTheDocument();
  });

  it('moves a column marked as cardAction to the card footer even with a function header', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    const withAction = [
      ...columns,
      { id: 'actions', header: () => <span className="sr-only">Acciones</span>, enableSorting: false, meta: { cardAction: true }, cell: () => <a href="/x">Abrir</a> },
    ];
    renderTable({ columns: withAction, renderExpanded: () => <p>Detalle</p>, expandLabel: 'Ver partes' });

    const footer = screen.getAllByRole('link', { name: 'Abrir' })[0].closest('.border-t');
    expect(within(footer).getByRole('button', { name: 'Ver partes' })).toBeInTheDocument();
  });

  it('keeps a function header column without cardAction as a loose field in the card', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    const withAction = [
      ...columns,
      { id: 'actions', header: () => <span className="sr-only">Acciones</span>, enableSorting: false, cell: () => <a href="/x">Abrir</a> },
    ];
    renderTable({ columns: withAction, renderExpanded: () => <p>Detalle</p>, expandLabel: 'Ver partes' });

    expect(screen.getAllByRole('link', { name: 'Abrir' })[0].closest('.border-t')).toBeNull();
  });

  it('capitalizes the filter label in the mobile toolbar', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    renderTable();

    expect(screen.getAllByText('Estado').length).toBeGreaterThan(0);
    expect(screen.queryByText('estado')).not.toBeInTheDocument();
  });

  it('lays out a card block column with its label above the value', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    const block = [columns[0], { ...columns[1], meta: { cardBlock: true } }];
    renderTable({ columns: block });

    expect(screen.getAllByText('Estado')[0].parentElement).toHaveClass('flex-col');
  });

  it('hides columns marked hideInCard on mobile', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    const hidden = [columns[0], { ...columns[1], meta: { hideInCard: true } }];
    renderTable({ columns: hidden });

    expect(screen.queryByText('Estado')).not.toBeInTheDocument();
  });

  describe('compact layout', () => {
    const stickyColumns = [{ ...columns[0], meta: { stickyStart: true } }, columns[1]];

    it('pins the first column and keeps rows at 46px', () => {
      renderTable({ compact: true, columns: stickyColumns });

      const firstCell = screen.getAllByRole('row')[1].querySelector('td');
      expect(firstCell).toHaveClass('sticky', 'left-0');
      expect(screen.getAllByRole('row')[1]).toHaveClass('h-[46px]');
      expect(screen.getAllByRole('columnheader')[0]).toHaveClass('sticky', 'left-0');
    });

    it('paints the header with the table head token and never the dialog background', () => {
      const { container } = renderTable({ compact: true, columns: stickyColumns });

      expect(container.querySelector('thead')).toHaveClass('bg-(--table-head-bg)');
      expect(container.querySelector('thead')).not.toHaveClass('bg-dialog-bg');
      screen.getAllByRole('columnheader').forEach((header) => {
        expect(header).not.toHaveClass('bg-dialog-bg');
      });
      expect(screen.getAllByRole('columnheader')[0]).toHaveClass('bg-(--table-head-bg)');
    });

    it('renders the same header classes with and without compact', () => {
      const compactRender = renderTable({ compact: true });
      const compactHead = compactRender.container.querySelector('thead').className;
      compactRender.unmount();
      const regularRender = renderTable({});

      expect(regularRender.container.querySelector('thead').className).toBe(compactHead);
    });

    it('renders the overflow indicator hidden while nothing overflows', () => {
      renderTable({ compact: true, columns: stickyColumns });

      expect(screen.getByTestId('overflow-indicator')).toHaveClass('opacity-0');
    });

    it('shows the overflow indicator while the rows are wider than the table container', () => {
      stubElementWidths({ scrollWidth: 640, clientWidth: 320 });
      renderTable({ compact: true, columns: stickyColumns });

      expect(screen.getByTestId('overflow-indicator')).toHaveClass('opacity-100');
    });

    it('shows the more columns pill at the bottom right instead of a centered arrow', () => {
      stubElementWidths({ scrollWidth: 640, clientWidth: 320 });
      renderTable({ compact: true, columns: stickyColumns });

      const indicator = screen.getByTestId('overflow-indicator');
      expect(indicator).toHaveTextContent('Más columnas');
      expect(indicator).toHaveClass('bottom-2', 'right-2', 'pointer-events-none');
      expect(indicator).not.toHaveClass('inset-y-0');
    });

    it('hides the overflow indicator once the scroll reaches the end', () => {
      stubElementWidths({ scrollWidth: 640, clientWidth: 320 });
      const { container } = renderTable({ compact: true, columns: stickyColumns });
      expect(screen.getByTestId('overflow-indicator')).toHaveClass('opacity-100');

      const scroller = container.querySelector('.overflow-auto');
      scroller.scrollLeft = 320;
      fireEvent.scroll(scroller);

      expect(screen.getByTestId('overflow-indicator')).toHaveClass('opacity-0');
    });

    it('hides the overflow indicator when the rows fit the table container', () => {
      stubElementWidths({ scrollWidth: 320, clientWidth: 320 });
      renderTable({ compact: true, columns: stickyColumns });

      expect(screen.getByTestId('overflow-indicator')).toHaveClass('opacity-0');
    });

    it('shows the filter of another column from a header through filterColumnId', async () => {
      const user = userEvent.setup();
      const linked = [
        { ...columns[0], meta: { filterColumnId: 'status' } },
        { ...columns[1], meta: { ...columns[1].meta } },
      ];
      renderTable({ columns: linked, initialColumnVisibility: { status: false } });

      await user.click(screen.getByRole('button', { name: 'Filtrar por estado' }));
      await user.click(await screen.findByRole('checkbox', { name: /Baja/ }));

      expect(bodyNames()).toEqual(['Beta', 'Gamma']);
    });
  });

  it('filters by the controlled column filters and reports changes made from the header filter', async () => {
    const onColumnFiltersChange = vi.fn();
    const user = userEvent.setup();
    renderTable({ columnFilters: [{ id: 'status', value: ['B'] }], onColumnFiltersChange });

    expect(bodyNames()).toEqual(['Alfa']);

    await user.click(screen.getByRole('button', { name: 'Filtrar por estado (filtro activo)' }));
    await user.click(screen.getByRole('checkbox', { name: /Activo/ }));

    expect(onColumnFiltersChange).toHaveBeenCalled();
  });

  it('renders the cell of a rowHeader column as a row header', () => {
    const withHeader = [{ ...columns[0], meta: { rowHeader: true } }, columns[1]];
    renderTable({ columns: withHeader });

    expect(screen.getByRole('rowheader', { name: 'Beta' })).toHaveAttribute('scope', 'row');
  });

  it('marks every column header with scope col', () => {
    renderTable();

    const headers = screen.getAllByRole('columnheader');
    expect(headers.length).toBeGreaterThan(0);
    headers.forEach((header) => expect(header).toHaveAttribute('scope', 'col'));
  });

  it('names the card list with the caption on mobile', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    render(<DataTable columns={columns} data={data} getRowId={(row) => String(row.id)} caption="Personas" />);

    expect(screen.getByRole('group', { name: 'Personas' })).toBeInTheDocument();
  });

  it('does not expose an anonymous group on mobile cards when there is no caption', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    render(<DataTable columns={columns} data={data} getRowId={(row) => String(row.id)} />);

    expect(screen.queryByRole('group')).toBeNull();
  });
});

describe('DataTable standard box and rows', () => {
  it('draws a single rounded box around the table and its footer', () => {
    const { container } = renderTable();

    const frame = container.firstElementChild;
    expect(frame).toHaveClass('rounded-card', 'border', 'px-4');
    expect(frame).toContainElement(screen.getByRole('table'));
    expect(frame).toContainElement(screen.getByRole('status'));
  });

  it('adds a chevron and calls onRowClick when the row opens a detail', async () => {
    const onRowClick = vi.fn();
    const user = userEvent.setup();
    const { container } = renderTable({ onRowClick });

    expect(container.querySelectorAll('tbody tr svg.lucide-chevron-right')).toHaveLength(3);
    await user.click(screen.getByText('Alfa'));

    expect(onRowClick).toHaveBeenCalledWith(expect.objectContaining({ id: 2 }));
  });

  it('draws no chevron when rows are not clickable', () => {
    const { container } = renderTable();

    expect(container.querySelector('svg.lucide-chevron-right')).toBeNull();
  });

  it('shows the chevron and one label per field on mobile cards', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    const titled = [{ ...columns[0], meta: { cardTitle: true } }, columns[1]];
    const { container } = renderTable({ columns: titled, onRowClick: vi.fn() });

    expect(container.querySelectorAll('svg.lucide-chevron-right')).toHaveLength(3);
    expect(screen.getAllByText('Estado')).toHaveLength(3);
    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 1–3 de 3');
  });

  it('keeps the empty state inside the box', () => {
    const { container } = renderTable({ data: [], emptyState: <p>Todavía no hay filas</p> });

    expect(container.firstElementChild).toHaveClass('rounded-card');
    expect(container.firstElementChild).toHaveTextContent('Todavía no hay filas');
  });

  it('keeps the error state inside the box with a retry action', async () => {
    const onRetry = vi.fn();
    const user = userEvent.setup();
    const { container } = renderTable({ isError: true, onRetry });

    expect(container.firstElementChild).toHaveClass('rounded-card');
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(onRetry).toHaveBeenCalled();
  });
});

describe('DataTable clickable rows', () => {
  const menuColumns = [
    ...columns,
    { id: 'actions', header: '', enableSorting: false, cell: () => <button type="button">Editar</button> },
  ];

  it('opensTheRowWithEnterAndSpace', async () => {
    const onRowClick = vi.fn();
    const user = userEvent.setup();
    renderTable({ onRowClick });

    screen.getByRole('row', { name: /Beta/ }).focus();
    await user.keyboard('{Enter}');
    await user.keyboard(' ');

    expect(onRowClick).toHaveBeenCalledTimes(2);
    expect(onRowClick).toHaveBeenLastCalledWith(data[0]);
  });

  it('doesNotOpenTheRowFromAButtonInsideIt', async () => {
    const onRowClick = vi.fn();
    const user = userEvent.setup();
    renderTable({ columns: menuColumns, onRowClick });

    const button = within(screen.getByRole('row', { name: /Beta/ })).getByRole('button', { name: 'Editar' });
    await user.click(button);
    button.focus();
    await user.keyboard('{Enter}');

    expect(onRowClick).not.toHaveBeenCalled();
  });

  it('leavesRowsWithoutDestinationInert', async () => {
    const onRowClick = vi.fn();
    const user = userEvent.setup();
    renderTable({ onRowClick, isRowClickable: (row) => row.status === 'A' });

    const inert = screen.getByRole('row', { name: /Alfa/ });
    await user.click(within(inert).getByText('Alfa'));

    expect(inert).not.toHaveAttribute('tabindex');
    expect(screen.getByRole('row', { name: /Beta/ })).toHaveAttribute('tabindex', '0');
    expect(onRowClick).not.toHaveBeenCalled();
  });
});

describe('DataTable cards without a title column', () => {
  it('still shows the chevron on clickable cards', () => {
    const columns = [{ id: 'name', header: 'Name', accessorKey: 'name' }];
    const viewport = window.matchMedia;
    window.matchMedia = (query) => ({ matches: true, media: query, addEventListener() {}, removeEventListener() {} });

    const { container } = render(<DataTable columns={columns} data={[{ name: 'Row' }]} getRowId={(row) => row.name} onRowClick={() => {}} />);

    expect(container.querySelector('svg')).not.toBeNull();
    window.matchMedia = viewport;
  });
});
