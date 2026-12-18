import { describe, expect, it, vi } from 'vitest';
import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes, useLocation } from 'react-router-dom';
import { renderWithProviders } from '@/test/renderWithProviders';
import { BandejaTramites } from './BandejaTramites';

const pending = [
  { id: 1, name: 'Reciente', at: '2026-10-20T10:00:00' },
  { id: 2, name: 'Antigua', at: '2026-09-01T10:00:00' },
];
const history = [{ id: 3, name: 'Decidida', at: '2026-08-01T10:00:00' }];

function getRowPath(item) {
  return `/tray/${item.id}`;
}
function getRowTitle(item) {
  return item.name;
}
function renderStatus() {
  return <span>Estado</span>;
}
function getSearchText(item) {
  return item.name;
}
function getDate(item) {
  return new Date(item.at);
}

function loaded(data) {
  return () => ({ data, isLoading: false, isError: false });
}

function trayProps(extraProps = {}) {
  return {
    title: 'Bandeja de prueba',
    description: 'Descripción de la bandeja',
    usePendingList: loaded(pending),
    useHistoryList: loaded(history),
    getRowPath,
    getRowTitle,
    renderStatus,
    getSearchText,
    getDate,
    ...extraProps,
  };
}

function LocationProbe() {
  const location = useLocation();
  return <div data-testid="search">{location.search}</div>;
}

function mount(route = '/tray', extraProps = {}) {
  return renderWithProviders(
    <>
      <Routes>
        <Route path="/tray" element={<BandejaTramites {...trayProps(extraProps)} />} />
        <Route path="/tray/:id" element={<div>Detalle</div>} />
      </Routes>
      <LocationProbe />
    </>,
    { route },
  );
}

function rowNames() {
  return screen
    .getAllByRole('row')
    .slice(1)
    .map((row) => within(row).getAllByRole('cell')[0].textContent);
}

describe('BandejaTramites', () => {
  it('lists the oldest pending item first by default and shows the count per tab', () => {
    mount();

    expect(rowNames()).toEqual(['Antigua', 'Reciente']);
    expect(screen.getByRole('button', { name: /^Pendientes\s?2$/ })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /^Historial\s?1$/ })).toBeInTheDocument();
  });

  it('has a single page heading with its description and no loose back link', () => {
    mount();

    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
    expect(screen.getByRole('heading', { level: 1, name: 'Bandeja de prueba' })).toBeInTheDocument();
    expect(screen.getByText('Descripción de la bandeja')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /Aprobaciones/ })).not.toBeInTheDocument();
  });

  it('keeps the tab and the search in the URL', async () => {
    const user = userEvent.setup();
    mount();

    await user.click(screen.getByRole('button', { name: /^Historial\s?1$/ }));
    expect(screen.getByTestId('search')).toHaveTextContent('tab=historial');
    expect(screen.getByText('Decidida')).toBeInTheDocument();

    await user.type(screen.getByRole('searchbox', { name: 'Buscar trámites' }), 'zzz');
    expect(await screen.findByText('Nada coincide con la búsqueda')).toBeInTheDocument();
    expect(screen.getByTestId('search')).toHaveTextContent('q=zzz');
  });

  it('restores the state from the URL', () => {
    mount('/tray?tab=historial');

    expect(screen.getByText('Decidida')).toBeInTheDocument();
    expect(screen.queryByText('Antigua')).not.toBeInTheDocument();
  });

  it('renders every row title as a real link to the detail', () => {
    mount();

    expect(screen.getByRole('link', { name: 'Antigua' })).toHaveAttribute('href', '/tray/2');
  });

  it('opens the detail when the row is clicked', async () => {
    const user = userEvent.setup();
    mount();

    await user.click(screen.getAllByText('Estado', { selector: 'span' })[0]);

    expect(await screen.findByText('Detalle')).toBeInTheDocument();
  });

  it('offers a single date filter in the table header and no loose native date inputs', async () => {
    const user = userEvent.setup();
    const { container } = mount();

    expect(container.querySelectorAll('input[type="date"]')).toHaveLength(0);
    expect(screen.queryByLabelText('Ordenar')).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Filtrar por solicitado' }));

    expect(screen.getByLabelText('solicitado: desde')).toBeInTheDocument();
    expect(screen.getByLabelText('solicitado: hasta')).toBeInTheDocument();
  });

  it('filters by the local day through the date filter', async () => {
    const user = userEvent.setup();
    mount('/tray', {
      usePendingList: loaded([
        { id: 1, name: 'Pedido de anoche', at: '2026-10-02T22:00:00' },
        { id: 2, name: 'Pedido de hoy', at: '2026-10-03T09:00:00' },
      ]),
    });

    await user.click(screen.getByRole('button', { name: 'Filtrar por solicitado' }));
    fireEvent.change(screen.getByLabelText('solicitado: desde'), { target: { value: '2026-10-03' } });

    await waitFor(() => expect(screen.queryByText('Pedido de anoche')).not.toBeInTheDocument());
    expect(screen.getByText('Pedido de hoy')).toBeInTheDocument();
  });

  it('relabels the date column in the history tab', () => {
    mount('/tray?tab=historial');

    expect(screen.getByRole('columnheader', { name: /Decidido/ })).toBeInTheDocument();
  });

  it('paginates by 10 with the shown range of the total', () => {
    const many = Array.from({ length: 30 }, (_, index) => ({ id: index + 1, name: `Trámite ${index + 1}`, at: '2026-09-01T10:00:00' }));
    mount('/tray', { usePendingList: loaded(many) });

    expect(screen.getByText('Mostrando 1–10 de 30')).toBeInTheDocument();
    expect(screen.getAllByRole('row')).toHaveLength(11);
    expect(screen.getByRole('button', { name: /Siguiente/ })).toBeEnabled();
  });
});

describe('BandejaTramites — load failure', () => {
  function failing(refetch) {
    return () => ({ data: undefined, isLoading: false, isError: true, error: new Error('boom'), refetch });
  }

  it('shows the error state instead of the empty state and retries the pending list', async () => {
    const refetch = vi.fn();
    const user = userEvent.setup();
    renderWithProviders(
      <BandejaTramites {...trayProps({ usePendingList: failing(refetch), useHistoryList: failing(refetch), resource: 'los trámites' })} />,
    );

    expect(screen.getByText('No pudimos cargar los trámites.')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(refetch).toHaveBeenCalledTimes(1);
  });

  it('relabels the tabs when configured', () => {
    renderWithProviders(<BandejaTramites {...trayProps({ pendingLabel: 'Por verificar', showHistoryCount: false })} />);

    expect(screen.getByRole('button', { name: /^Por verificar\s?2$/ })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Historial' })).toBeInTheDocument();
  });
});

describe('BandejaTramites with a pending status in the URL', () => {
  it('shows the pending list when the URL asks for PENDING', () => {
    mount('/tray?status=PENDING', { pendingStatus: 'PENDING' });

    expect(screen.getByRole('button', { name: /^Pendientes\s?2$/ })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getAllByText(/Reciente|Antigua/)).toHaveLength(2);
  });

  it('ignores an unknown status and keeps the tab from the URL', () => {
    mount('/tray?status=DESCONOCIDO&tab=historial', { pendingStatus: 'PENDING' });

    expect(screen.getByRole('button', { name: /^Historial\s?1$/ })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByText('Decidida')).toBeInTheDocument();
  });

  it('writes PENDING to the URL when the user returns to pending, and drops it for history', async () => {
    const user = userEvent.setup();
    mount('/tray?status=PENDING', { pendingStatus: 'PENDING' });

    await user.click(screen.getByRole('button', { name: /^Historial\s?1$/ }));
    expect(screen.getByTestId('search')).toHaveTextContent('tab=historial');
    expect(screen.getByTestId('search')).not.toHaveTextContent('status=');
    expect(screen.getByText('Decidida')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /^Pendientes\s?2$/ }));
    expect(screen.getByTestId('search')).toHaveTextContent('status=PENDING');
    expect(screen.getByTestId('search')).not.toHaveTextContent('tab=historial');
    expect(screen.getAllByText(/Reciente|Antigua/)).toHaveLength(2);
  });

  it('prefers the pending status over the history tab in the URL', () => {
    mount('/tray?tab=historial&status=PENDING', { pendingStatus: 'PENDING' });

    expect(screen.getByRole('button', { name: /^Pendientes\s?2$/ })).toHaveAttribute('aria-pressed', 'true');
  });

  it('keeps the status when the user searches', async () => {
    const user = userEvent.setup();
    mount('/tray?status=PENDING', { pendingStatus: 'PENDING' });

    await user.type(screen.getByRole('searchbox', { name: 'Buscar trámites' }), 'Antigua');

    expect(await screen.findByTestId('search')).toHaveTextContent('status=PENDING');
    expect(screen.getByText('Antigua')).toBeInTheDocument();
  });

  it('leaves the URL untouched when no pending status is configured', async () => {
    const user = userEvent.setup();
    mount('/tray?tab=historial&status=PENDING');

    expect(screen.getByRole('button', { name: /^Historial\s?1$/ })).toHaveAttribute('aria-pressed', 'true');

    await user.click(screen.getByRole('button', { name: /^Pendientes\s?2$/ }));
    expect(screen.getByTestId('search')).toHaveTextContent('status=PENDING');
    expect(screen.getByTestId('search')).not.toHaveTextContent('tab=historial');
    expect(screen.getAllByText(/Reciente|Antigua/)).toHaveLength(2);
  });
});
