import { describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { FilterSummary } from './FilterSummary';
import { TableToolbar } from './TableToolbar';

describe('FilterSummary', () => {
  it('renders nothing without active filters', () => {
    const { container } = render(<FilterSummary count={0} onClear={vi.fn()} />);

    expect(container).toBeEmptyDOMElement();
  });

  it('uses the singular for one filter and the plural for several', () => {
    const { rerender } = render(<FilterSummary count={1} onClear={vi.fn()} />);

    expect(screen.getByText('1 filtro activo')).toBeInTheDocument();

    rerender(<FilterSummary count={3} onClear={vi.fn()} />);

    expect(screen.getByText('3 filtros activos')).toBeInTheDocument();
  });

  it('names the active filters after the count when a description is given', () => {
    render(<FilterSummary count={1} description="Vencimiento: Vencidas" onClear={vi.fn()} />);

    expect(screen.getByText('1 filtro activo · Vencimiento: Vencidas')).toBeInTheDocument();
  });

  it('clears all the filters from the Limpiar todos button', async () => {
    const onClear = vi.fn();
    render(<FilterSummary count={2} onClear={onClear} />);

    await userEvent.click(screen.getByRole('button', { name: 'Limpiar todos' }));

    expect(onClear).toHaveBeenCalledTimes(1);
  });
});

describe('TableToolbar', () => {
  it('debounces the search and reports it once', async () => {
    const onSearchChange = vi.fn();
    const user = userEvent.setup();
    render(<TableToolbar onSearchChange={onSearchChange} searchLabel="Buscar interesado" />);

    await user.type(screen.getByRole('searchbox', { name: 'Buscar interesado' }), 'mat');

    expect(onSearchChange).not.toHaveBeenCalled();
    await waitFor(() => expect(onSearchChange).toHaveBeenCalledTimes(1));
    expect(onSearchChange).toHaveBeenCalledWith('mat');
  });

  it('shows the summary, the clear action and the primary action', () => {
    render(
      <TableToolbar activeFilters={2} onClearFilters={vi.fn()}>
        <button type="button">Pedir oferta</button>
      </TableToolbar>,
    );

    expect(screen.getByText('2 filtros activos')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Pedir oferta' })).toBeInTheDocument();
  });
});
