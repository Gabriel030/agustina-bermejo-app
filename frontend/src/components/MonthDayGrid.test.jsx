import { useState } from 'react';
import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MonthDayGrid } from './MonthDayGrid';

function Harness({ onSelect = () => {}, selectedIso = null, initialFocusDay }) {
  const [view, setView] = useState({ year: 2026, month: 10 });
  return (
    <>
    <button type="button" onClick={() => setView((v) => ({ ...v, month: v.month + 1 }))}>next</button>
    <button type="button" onClick={() => setView((v) => ({ ...v, month: v.month - 1 }))}>prev</button>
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
    </>
  );
}

describe('MonthDayGrid', () => {
  it('keeps a single tab stop on the first day by default', () => {
    render(<Harness />);
    const stops = screen.getAllByRole('button').filter((button) => button.dataset.day && button.tabIndex === 0);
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

  it('does not steal focus when the month changes from outside after keyboard navigation', async () => {
    render(<Harness />);
    await userEvent.click(screen.getByRole('button', { name: '2026-11-30' }));
    await userEvent.keyboard('{ArrowRight}');
    await userEvent.click(screen.getByRole('button', { name: 'next' }));
    await userEvent.click(screen.getByRole('button', { name: 'prev' }));
    expect(screen.getByRole('button', { name: 'prev' })).toHaveFocus();
  });
});
