import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { ProgressBar } from './ProgressBar';

describe('ProgressBar', () => {
  it('exposes the clamped value', () => {
    render(<ProgressBar value={140} label="Avance" />);
    expect(screen.getByRole('progressbar', { name: 'Avance' })).toHaveAttribute('aria-valuenow', '100');
  });

  it('names the bar with its aria label when no visible label is shown', () => {
    render(<ProgressBar value={28} ariaLabel="Inasistencias" />);
    expect(screen.getByRole('progressbar', { name: 'Inasistencias' })).toHaveAttribute('aria-valuetext', '28 %');
    expect(screen.queryByText('Inasistencias')).not.toBeInTheDocument();
  });

  it('animates width with the slow scale token and the standard curve', () => {
    render(<ProgressBar value={40} />);
    const fill = screen.getByRole('progressbar').firstChild;
    expect(fill).toHaveClass('transition-[width]', 'duration-(--dur-slow)', 'ease-(--ease-out)');
    expect(fill.className).not.toMatch(/transition-all|duration-500/);
  });
});
