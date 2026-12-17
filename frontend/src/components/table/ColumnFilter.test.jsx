import { describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ColumnFilter } from './ColumnFilter';

const options = [
  { value: 'A', label: 'Activo', count: 3 },
  { value: 'B', label: 'Baja', count: 1 },
];

describe('ColumnFilter', () => {
  it('chooses a single option and clears it when it is chosen again in single mode', async () => {
    const user = userEvent.setup();
    const onChange = vi.fn();
    const { rerender } = render(<ColumnFilter label="término" options={options} onChange={onChange} single />);

    await user.click(screen.getByRole('button', { name: 'Filtrar por término' }));
    expect(screen.queryByRole('checkbox', { name: 'Seleccionar todo' })).not.toBeInTheDocument();
    await user.click(screen.getByRole('checkbox', { name: /Baja/ }));

    expect(onChange).toHaveBeenLastCalledWith(['B']);

    rerender(<ColumnFilter label="término" options={options} selected={['B']} onChange={onChange} single />);
    await user.click(screen.getByRole('checkbox', { name: /Baja/ }));

    expect(onChange).toHaveBeenLastCalledWith(undefined);
  });

  it('shows the value counts next to each option', async () => {
    const user = userEvent.setup();
    render(<ColumnFilter label="estado" options={options} onChange={vi.fn()} />);

    await user.click(screen.getByRole('button', { name: 'Filtrar por estado' }));

    expect(screen.getByRole('checkbox', { name: /Activo/ }).closest('label')).toHaveTextContent('3');
  });

  it('marks the trigger as active with the selected count and an accessible name', () => {
    render(<ColumnFilter label="estado" options={options} selected={['A']} onChange={vi.fn()} />);

    const trigger = screen.getByRole('button', { name: 'Filtrar por estado (filtro activo)' });

    expect(trigger).toHaveTextContent('1');
    expect(trigger).toHaveAttribute('data-filtering', 'true');
  });

  it('exposes the popover through aria-controls and returns focus to the trigger on Escape', async () => {
    const user = userEvent.setup();
    render(<ColumnFilter label="estado" options={options} onChange={vi.fn()} />);
    const trigger = screen.getByRole('button', { name: 'Filtrar por estado' });

    await user.click(trigger);
    const dialog = screen.getByRole('dialog', { name: 'Filtro de estado' });

    expect(trigger).toHaveAttribute('aria-controls', dialog.id);

    await user.keyboard('{Escape}');

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(trigger).toHaveFocus();
  });

  it('closes the popover with the Listo button', async () => {
    const user = userEvent.setup();
    render(<ColumnFilter label="estado" options={options} onChange={vi.fn()} />);

    await user.click(screen.getByRole('button', { name: 'Filtrar por estado' }));
    await user.click(screen.getByRole('button', { name: 'Listo' }));

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  });

  it('reports the remaining values when one option is unchecked', async () => {
    const onChange = vi.fn();
    const user = userEvent.setup();
    render(<ColumnFilter label="estado" options={options} onChange={onChange} />);

    await user.click(screen.getByRole('button', { name: 'Filtrar por estado' }));
    await user.click(screen.getByRole('checkbox', { name: /Baja/ }));

    expect(onChange).toHaveBeenCalledWith(['A']);
  });

  describe('text variant', () => {
    it('applies the typed text once after the debounce', async () => {
      const onChange = vi.fn();
      const user = userEvent.setup();
      render(<ColumnFilter type="text" label="nombre" onChange={onChange} />);

      await user.click(screen.getByRole('button', { name: 'Filtrar por nombre' }));
      await user.type(screen.getByRole('searchbox', { name: 'Buscar en nombre' }), 'lau');

      expect(onChange).not.toHaveBeenCalled();
      await waitFor(() => expect(onChange).toHaveBeenCalledTimes(1));
      expect(onChange).toHaveBeenCalledWith('lau');
    });

    it('clears the filter right away', async () => {
      const onChange = vi.fn();
      const user = userEvent.setup();
      render(<ColumnFilter type="text" label="nombre" selected="lau" onChange={onChange} />);

      await user.click(screen.getByRole('button', { name: 'Filtrar por nombre (filtro activo)' }));
      await user.click(screen.getByRole('button', { name: 'Limpiar filtro' }));

      expect(onChange).toHaveBeenCalledWith(undefined);
    });
  });

  describe('range variant', () => {
    it('prefixes amounts with a peso sign and accepts decimal values', async () => {
      const user = userEvent.setup();
      render(<ColumnFilter type="range" rangeKind="amount" label="costo" onChange={vi.fn()} />);

      await user.click(screen.getByRole('button', { name: 'Filtrar por costo' }));
      const from = screen.getByLabelText('costo: desde');

      expect(from).toHaveAttribute('step', 'any');
      expect(screen.getAllByText('$').length).toBeGreaterThan(0);
    });

    it('applies a valid range after the debounce', async () => {
      const onChange = vi.fn();
      const user = userEvent.setup();
      render(<ColumnFilter type="range" rangeKind="amount" label="costo" onChange={onChange} />);

      await user.click(screen.getByRole('button', { name: 'Filtrar por costo' }));
      await user.type(screen.getByLabelText('costo: desde'), '12500.5');
      await user.type(screen.getByLabelText('costo: hasta'), '90000');

      await waitFor(() => expect(onChange).toHaveBeenLastCalledWith({ from: '12500.5', to: '90000' }));
    });

    it('shows an associated error and does not apply a range whose lower bound exceeds the upper one', async () => {
      const onChange = vi.fn();
      const user = userEvent.setup();
      render(<ColumnFilter type="range" rangeKind="amount" label="costo" onChange={onChange} />);

      await user.click(screen.getByRole('button', { name: 'Filtrar por costo' }));
      await user.type(screen.getByLabelText('costo: desde'), '500');
      await user.type(screen.getByLabelText('costo: hasta'), '100');

      const alert = await screen.findByRole('alert');

      expect(alert).toHaveTextContent(/no puede superar/);
      expect(screen.getByLabelText('costo: desde')).toHaveAttribute('aria-describedby', alert.id);
      expect(screen.getByLabelText('costo: desde')).toHaveAttribute('aria-invalid', 'true');
      await new Promise((resolve) => setTimeout(resolve, 450));
      expect(onChange).not.toHaveBeenCalledWith({ from: '500', to: '100' });
    });

    it('validates date ranges too', async () => {
      const user = userEvent.setup();
      render(<ColumnFilter type="range" rangeKind="date" label="fecha" onChange={vi.fn()} />);

      await user.click(screen.getByRole('button', { name: 'Filtrar por fecha' }));
      await user.type(screen.getByLabelText('fecha: desde'), '2026-12-31');
      await user.type(screen.getByLabelText('fecha: hasta'), '2026-01-01');

      expect(await screen.findByRole('alert')).toHaveTextContent(/fecha/);
    });
  });

  describe('single selection', () => {
    it('starts with nothing checked and replaces the selection with the chosen option', async () => {
      const user = userEvent.setup();
      const onChange = vi.fn();
      render(<ColumnFilter label="estado" options={options} onChange={onChange} single />);

      await user.click(screen.getByRole('button', { name: 'Filtrar por estado' }));

      expect(screen.queryByText('Seleccionar todo')).not.toBeInTheDocument();
      expect(screen.getByRole('checkbox', { name: /Activo/ })).not.toBeChecked();
      await user.click(screen.getByRole('checkbox', { name: /Baja/ }));
      expect(onChange).toHaveBeenCalledWith(['B']);
    });

    it('clears the filter when the chosen option is pressed again', async () => {
      const user = userEvent.setup();
      const onChange = vi.fn();
      render(<ColumnFilter label="estado" options={options} selected={['A']} onChange={onChange} single />);

      await user.click(screen.getByRole('button', { name: 'Filtrar por estado (filtro activo)' }));
      await user.click(screen.getByRole('checkbox', { name: /Activo/ }));

      expect(onChange).toHaveBeenCalledWith(undefined);
    });
  });
});
