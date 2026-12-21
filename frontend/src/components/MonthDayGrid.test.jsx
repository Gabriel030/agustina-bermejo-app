import { useState } from 'react';
import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MonthDayGrid } from './MonthDayGrid';
import { toIsoDate } from '@/lib/calendario';

function Harness({ onSelect = () => {}, selectedIso = null, initialFocusDay }) {
  const [view, setView] = useState({ year: 2026, month: 10 });
  return (
    <MonthDayGrid
      year={view.year}
      month={view.month}
      selectedIso={selectedIso}
      onSelect={onSelect}
      onNavigate={(year, month) => setView({ year, month })}
      initialFocusDay={initialFocusDay}
      renderDay={({ day, iso, cellProps, choose }) => (
        <button type="button" {...cellProps} aria-label={iso} onClick={choose}>
          {day}
        </button>
      )}
    />
  );
}

describe('MonthDayGrid', () => {
  it('formats an iso date from year, zero based month and day', () => {
    expect(toIsoDate(2026, 0, 5)).toBe('2026-01-05');
  });

  it('keeps a single tab stop on the first day by default', () => {
    render(<Harness />);
    const stops = screen.getAllByRole('button').filter((button) => button.tabIndex === 0);
    expect(stops).toHaveLength(1);
    expect(stops[0]).toHaveAccessibleName('2026-11-01');
  });

  it('starts the tab stop on the requested day', () => {
    render(<Harness initialFocusDay={17} />);
    expect(screen.getByRole('button', { name: '2026-11-17' })).toHaveAttribute('tabindex', '0');
  });

  it('reports the chosen day and marks the selected cell', async () => {
    const onSelect = vi.fn();
    render(<Harness onSelect={onSelect} selectedIso="2026-11-04" />);
    await userEvent.click(screen.getByRole('button', { name: '2026-11-09' }));
    expect(onSelect).toHaveBeenCalledWith('2026-11-09');
    expect(screen.getByRole('button', { name: '2026-11-04' }).closest('[role="gridcell"]')).toHaveAttribute('aria-selected', 'true');
  });

  it('moves across months with the keyboard', async () => {
    render(<Harness />);
    await userEvent.click(screen.getByRole('button', { name: '2026-11-30' }));
    await userEvent.keyboard('{ArrowRight}');
    expect(screen.getByRole('button', { name: '2026-12-01' })).toHaveFocus();
  });
});
