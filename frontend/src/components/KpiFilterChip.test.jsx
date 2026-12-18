import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { KpiFilterChip } from './KpiFilterChip';

describe('KpiFilterChip', () => {
  it('exposesTheCountAndLabelAsAToggleButtonWithItsPressedState', () => {
    render(<KpiFilterChip label="Cerradas" count={4} pressed onClick={() => {}} />);

    const chip = screen.getByRole('button', { name: '4 Cerradas' });
    expect(chip).toHaveAttribute('aria-pressed', 'true');
  });

  it('reportsNotPressedWhenTheFilterIsInactive', () => {
    render(<KpiFilterChip label="Cerradas" count={4} pressed={false} onClick={() => {}} />);

    expect(screen.getByRole('button', { name: '4 Cerradas' })).toHaveAttribute('aria-pressed', 'false');
  });

  it('callsOnClickWhenChosen', async () => {
    const onClick = vi.fn();
    render(<KpiFilterChip label="Cerradas" count={4} pressed={false} onClick={onClick} />);

    await userEvent.click(screen.getByRole('button', { name: '4 Cerradas' }));

    expect(onClick).toHaveBeenCalledTimes(1);
  });

  it('rendersTheInlineVariantWithItsOwnAccessibleName', () => {
    render(<KpiFilterChip variant="inline" label="Aprobados" count={7} pressed ariaLabel="Aprobados: 7. Filtrar la planilla" onClick={() => {}} />);

    const chip = screen.getByRole('button', { name: 'Aprobados: 7. Filtrar la planilla' });
    expect(chip).toHaveAttribute('aria-pressed', 'true');
    expect(chip).toHaveClass('ring-2', 'ring-primary');
    expect(chip).not.toHaveClass('bg-accent-soft');
  });

  it('highlightsThePressedCardVariantWithTheAccentSurface', () => {
    render(<KpiFilterChip label="Cerradas" count={4} pressed onClick={() => {}} />);

    expect(screen.getByRole('button', { name: '4 Cerradas' })).toHaveClass('bg-accent-soft', 'border-primary');
  });

  it('paintsTheCountWithTheDangerTokenOnlyWhenTheToneAsksForIt', () => {
    const { rerender } = render(<KpiFilterChip label="Fallidos" count={6} pressed={false} tone="danger" onClick={() => {}} />);
    expect(screen.getByText('6')).toHaveClass('text-danger');
    rerender(<KpiFilterChip label="Fallidos" count={6} pressed={false} onClick={() => {}} />);
    expect(screen.getByText('6')).not.toHaveClass('text-danger');
  });
});

describe('KpiFilterChip motion', () => {
  it('animates only colors with the fast token', () => {
    render(<KpiFilterChip label="Abiertos" count={3} pressed={false} onClick={() => {}} />);
    const chip = screen.getByRole('button');
    expect(chip).toHaveClass('transition-colors', 'duration-(--dur-fast)');
    expect(chip.className).not.toMatch(/transition-all/);
  });
});

describe('KpiFilterChip segmented', () => {
  it('exposesLabelThenCountWithItsPressedState', () => {
    render(<KpiFilterChip variant="segmented" label="Cerradas" count={4} pressed onClick={() => {}} />);

    const chip = screen.getByRole('button', { name: 'Cerradas 4' });
    expect(chip).toHaveAttribute('aria-pressed', 'true');
    expect(chip).toHaveAttribute('data-state', 'on');
    expect(chip).not.toHaveClass('bg-accent-soft');
  });

  it('marksTheInactiveChipAsOffAndKeepsTheFastColorTransitionOnly', () => {
    render(<KpiFilterChip variant="segmented" label="Cerradas" count={4} pressed={false} onClick={() => {}} />);

    const chip = screen.getByRole('button', { name: 'Cerradas 4' });
    expect(chip).toHaveAttribute('data-state', 'off');
    expect(chip.className).not.toMatch(/transition-all/);
  });

  it('drawsTheCountInACircleAfterTheLabel', () => {
    render(<KpiFilterChip variant="segmented" label="Cerradas" count={4} pressed onClick={() => {}} />);

    const count = screen.getByText('4');
    expect(count).toHaveAttribute('data-slot', 'segment-count');
    expect(count).toHaveClass('rounded-full');
    expect(screen.getByText('Cerradas').compareDocumentPosition(count) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it('omitsTheCircleWhenThereIsNoCount', () => {
    render(<KpiFilterChip variant="segmented" label="Todos" pressed onClick={() => {}} />);

    expect(screen.getByRole('button', { name: 'Todos' }).querySelector('[data-slot="segment-count"]')).toBeNull();
  });
});
