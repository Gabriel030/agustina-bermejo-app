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

  it('spans the last odd chip across both mobile columns so it is not orphaned', () => {
    render(<Harness />);

    expect(screen.getByRole('group', { name: 'Filtrar por estado' }).className).toContain(
      'max-sm:[&>button:last-of-type:nth-of-type(odd)]:col-span-2',
    );
  });
});
