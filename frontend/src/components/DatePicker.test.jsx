import { useState } from 'react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { DatePicker } from './DatePicker';
import { isoToDisplay, parseTypedDate } from '@/lib/calendario';
import { restoreViewport, useCompactViewport } from '@/test/compactViewport';

function Harness({ initial = '', onChange = () => {}, ...props }) {
  const [value, setValue] = useState(initial);
  return (
    <DatePicker
      id="when"
      aria-label="Fecha"
      value={value}
      onChange={(next) => {
        setValue(next);
        onChange(next);
      }}
      {...props}
    />
  );
}

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date'] });
  vi.setSystemTime(new Date(2026, 10, 15, 12));
});

afterEach(() => {
  vi.useRealTimers();
  restoreViewport();
});

describe('date helpers', () => {
  it('formats and parses dd/mm/aaaa', () => {
    expect(isoToDisplay('2026-11-05')).toBe('05/11/2026');
    expect(isoToDisplay('')).toBe('');
    expect(parseTypedDate('5/11/2026')).toBe('2026-11-05');
    expect(parseTypedDate('31/02/2026')).toBeNull();
    expect(parseTypedDate('hola')).toBeNull();
  });
});

describe('DatePicker typing', () => {
  it('shows the value as dd/mm/aaaa and emits the iso string on blur', async () => {
    const onChange = vi.fn();
    render(<Harness onChange={onChange} />);
    const input = screen.getByLabelText('Fecha');
    await userEvent.type(input, '03/11/2026');
    expect(onChange).not.toHaveBeenCalled();
    await userEvent.tab();
    expect(onChange).toHaveBeenCalledWith('2026-11-03');
    expect(input).toHaveValue('03/11/2026');
  });

  it('reports a non existent date and clears the value', async () => {
    const onChange = vi.fn();
    render(<Harness initial="2026-11-03" onChange={onChange} />);
    const input = screen.getByLabelText('Fecha');
    await userEvent.clear(input);
    await userEvent.type(input, '31/02/2026');
    await userEvent.tab();
    expect(screen.getByRole('alert')).toHaveTextContent('La fecha no existe');
    expect(input).toHaveAttribute('aria-invalid', 'true');
    expect(onChange).toHaveBeenLastCalledWith('');
  });

  it('reports a date out of range but still emits it', async () => {
    const onChange = vi.fn();
    render(<Harness min="2026-11-10" onChange={onChange} />);
    await userEvent.type(screen.getByLabelText('Fecha'), '01/11/2026');
    await userEvent.tab();
    expect(screen.getByRole('alert')).toHaveTextContent('fuera del rango');
    expect(onChange).toHaveBeenLastCalledWith('2026-11-01');
  });

  it('clears the value when the text is emptied', async () => {
    const onChange = vi.fn();
    render(<Harness initial="2026-11-03" onChange={onChange} />);
    await userEvent.clear(screen.getByLabelText('Fecha'));
    await userEvent.tab();
    expect(onChange).toHaveBeenLastCalledWith('');
  });

  it('keeps aria-describedby from the parent and adds the error id', async () => {
    render(<Harness aria-describedby="parent-error" />);
    const input = screen.getByLabelText('Fecha');
    expect(input).toHaveAttribute('aria-describedby', 'parent-error');
    await userEvent.type(input, '99/99/2026');
    await userEvent.tab();
    expect(input.getAttribute('aria-describedby')).toContain('parent-error');
    expect(input.getAttribute('aria-describedby')).toContain('when-date-error');
  });

  it('forwards the parent invalid flag', () => {
    render(<Harness aria-invalid />);
    expect(screen.getByLabelText('Fecha')).toHaveAttribute('aria-invalid', 'true');
  });

  it('disables the input and the calendar button', () => {
    render(<Harness disabled />);
    expect(screen.getByLabelText('Fecha')).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Abrir calendario' })).toBeDisabled();
  });
});

describe('DatePicker calendar', () => {
  it('opens on the month of the value and picks a day', async () => {
    const onChange = vi.fn();
    render(<Harness initial="2026-09-10" onChange={onChange} />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir calendario' }));
    expect(screen.getByRole('heading', { name: /Septiembre 2026/ })).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: /^20 de septiembre/ }));
    expect(onChange).toHaveBeenCalledWith('2026-09-20');
    expect(screen.queryByRole('grid')).not.toBeInTheDocument();
    expect(screen.getByLabelText('Fecha')).toHaveValue('20/09/2026');
  });

  it('announces today in the day name', async () => {
    render(<Harness initial="2026-11-03" />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir calendario' }));
    expect(screen.getByRole('button', { name: '15 de noviembre, hoy' })).toBeInTheDocument();
  });

  it('marks the selected day as pressed and says so in its name', async () => {
    render(<Harness initial="2026-11-03" />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir calendario' }));
    const day = screen.getByRole('button', { name: '3 de noviembre, seleccionado' });
    expect(day).toHaveAttribute('aria-pressed', 'true');
  });

  it('keeps unavailable days focusable, announced and not selectable', async () => {
    const onChange = vi.fn();
    render(<Harness min="2026-11-10" max="2026-11-20" onChange={onChange} />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir calendario' }));
    const early = screen.getByRole('button', { name: '5 de noviembre, no disponible' });
    expect(early).toHaveAttribute('aria-disabled', 'true');
    expect(early).not.toBeDisabled();
    await userEvent.click(early);
    expect(onChange).not.toHaveBeenCalled();
    await userEvent.click(screen.getByRole('button', { name: '25 de noviembre, no disponible' }));
    expect(onChange).not.toHaveBeenCalled();
    await userEvent.click(screen.getByRole('button', { name: '12 de noviembre' }));
    expect(onChange).toHaveBeenCalledWith('2026-11-12');
  });

  it('picks today and clears with the footer buttons', async () => {
    const onChange = vi.fn();
    render(<Harness initial="2026-09-10" onChange={onChange} />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir calendario' }));
    await userEvent.click(screen.getByRole('button', { name: 'Hoy' }));
    expect(onChange).toHaveBeenLastCalledWith('2026-11-15');
    await userEvent.click(screen.getByRole('button', { name: 'Abrir calendario' }));
    await userEvent.click(screen.getByRole('button', { name: 'Borrar' }));
    expect(onChange).toHaveBeenLastCalledWith('');
  });

  it('disables Hoy when today is outside the range', async () => {
    render(<Harness min="2026-12-01" />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir calendario' }));
    expect(screen.getByRole('button', { name: 'Hoy' })).toBeDisabled();
  });

  it('changes month with the arrows', async () => {
    render(<Harness initial="2026-11-03" />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir calendario' }));
    await userEvent.click(screen.getByRole('button', { name: 'Mes siguiente' }));
    expect(screen.getByRole('heading', { name: /Diciembre 2026/ })).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Mes anterior' }));
    await userEvent.click(screen.getByRole('button', { name: 'Mes anterior' }));
    expect(screen.getByRole('heading', { name: /Octubre 2026/ })).toBeInTheDocument();
  });

  it('navigates days with arrows, weeks and months', async () => {
    render(<Harness initial="2026-11-10" />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir calendario' }));
    const start = screen.getByRole('button', { name: '10 de noviembre, seleccionado' });
    expect(start).toHaveAttribute('tabindex', '0');
    start.focus();
    await userEvent.keyboard('{ArrowRight}');
    expect(screen.getByRole('button', { name: '11 de noviembre' })).toHaveFocus();
    await userEvent.keyboard('{ArrowDown}');
    expect(screen.getByRole('button', { name: '18 de noviembre' })).toHaveFocus();
    await userEvent.keyboard('{PageDown}');
    expect(screen.getByRole('button', { name: '18 de diciembre' })).toHaveFocus();
    await userEvent.keyboard('{Enter}');
    expect(screen.getByLabelText('Fecha')).toHaveValue('18/12/2026');
  });

  it('closes with Escape and returns focus to the calendar button', async () => {
    render(<Harness initial="2026-11-10" />);
    const trigger = screen.getByRole('button', { name: 'Abrir calendario' });
    await userEvent.click(trigger);
    await userEvent.keyboard('{Escape}');
    expect(screen.queryByRole('grid')).not.toBeInTheDocument();
    expect(trigger).toHaveFocus();
  });
});

describe('DatePicker range', () => {
  it('limits the end picker with the start value', async () => {
    function Range() {
      const [from, setFrom] = useState('2026-11-12');
      const [to, setTo] = useState('');
      return (
        <>
          <DatePicker id="from" aria-label="Desde" value={from} onChange={setFrom} />
          <DatePicker id="to" aria-label="Hasta" value={to} min={from} onChange={setTo} />
        </>
      );
    }
    render(<Range />);
    await userEvent.click(screen.getAllByRole('button', { name: 'Abrir calendario' })[1]);
    expect(screen.getByRole('button', { name: '5 de noviembre, no disponible' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '13 de noviembre' })).toBeInTheDocument();
  });
});

describe('DatePicker mobile', () => {
  it('opens the calendar in a bottom sheet', async () => {
    useCompactViewport();
    render(<Harness initial="2026-11-10" />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir calendario' }));
    const dialog = screen.getByRole('dialog');
    expect(dialog).toHaveAttribute('data-side', 'bottom');
    expect(within(dialog).getByText('Elegir fecha')).toBeInTheDocument();
    await userEvent.click(within(dialog).getByRole('button', { name: /^12 de noviembre/ }));
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(screen.getByLabelText('Fecha')).toHaveValue('12/11/2026');
  });

  it('returns focus to the calendar button when the sheet closes', async () => {
    useCompactViewport();
    render(<Harness initial="2026-11-10" />);
    const trigger = screen.getByRole('button', { name: 'Abrir calendario' });
    await userEvent.click(trigger);
    await userEvent.keyboard('{Escape}');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(trigger).toHaveFocus();
  });
});
