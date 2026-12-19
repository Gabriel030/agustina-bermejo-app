import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import { KpiFilterChip } from './KpiFilterChip';
import { KpiSegmentedGroup } from './KpiSegmentedGroup';

function Harness() {
  const [status, setStatus] = useState(null);
  return (
    <KpiSegmentedGroup label="Filtrar por estado">
      {[null, 'CLOSED'].map((value) => (
        <KpiFilterChip
          key={String(value)}
          variant="segmented"
          label={value ? 'Cerradas' : 'Todas'}
          count={3}
          pressed={status === value}
          onClick={() => setStatus(value)}
        />
      ))}
    </KpiSegmentedGroup>
  );
}

describe('KpiSegmentedGroup', () => {
  it('groupsTheChipsUnderOneLabelAndRendersTheSlidingIndicatorBehindThem', () => {
    render(<Harness />);

    const group = screen.getByRole('group', { name: 'Filtrar por estado' });
    expect(group).toContainElement(screen.getByRole('button', { name: 'Todas 3' }));
    expect(screen.getByTestId('segmented-indicator')).toHaveAttribute('aria-hidden', 'true');
  });

  it('movesThePressedStateWhenAnotherSegmentIsChosen', async () => {
    render(<Harness />);

    await userEvent.click(screen.getByRole('button', { name: 'Cerradas 3' }));

    expect(screen.getByRole('button', { name: 'Cerradas 3' })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByRole('button', { name: 'Todas 3' })).toHaveAttribute('aria-pressed', 'false');
  });

  it('animatesTheIndicatorWithTheBaseDurationToken', () => {
    render(<Harness />);

    const indicator = screen.getByTestId('segmented-indicator');
    expect(indicator).toHaveClass('duration-(--dur-base)');
    expect(indicator.className).not.toMatch(/transition-all/);
  });

  it('keeps up to three segments in a single row on mobile', () => {
    render(<Harness />);

    const className = screen.getByRole('group', { name: 'Filtrar por estado' }).className;
    expect(className).toContain('grid-flow-col');
    expect(className).toContain('max-sm:has-[>button:nth-of-type(4)]:grid-flow-row');
    expect(className).toContain('max-sm:has-[>button:nth-of-type(4)]:grid-cols-2');
  });

  it('spans the last odd chip across both columns only when there are four or more segments', () => {
    render(<Harness />);

    expect(screen.getByRole('group', { name: 'Filtrar por estado' }).className).toContain(
      'max-sm:has-[>button:nth-of-type(4)]:[&>button:last-of-type:nth-of-type(odd)]:col-span-2',
    );
  });

  it('lets the labels wrap so three long segments still fit in one row', () => {
    render(<Harness />);

    expect(screen.getByRole('group', { name: 'Filtrar por estado' }).className).toContain('max-sm:[&>button>span]:whitespace-normal');
  });

  it('lets the row scroll sideways instead of overlapping segments when the labels do not fit', () => {
    render(<Harness />);

    expect(screen.getByRole('group', { name: 'Filtrar por estado' }).className).toContain('max-sm:overflow-x-auto');
  });
});
