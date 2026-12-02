import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { ProgressBar } from './ProgressBar';

describe('ProgressBar', () => {
  it('exposes the clamped value', () => {
    render(<ProgressBar value={140} label="Avance" />);
    expect(screen.getByRole('progressbar', { name: 'Avance' })).toHaveAttribute('aria-valuenow', '100');
  });

  it('animates width with the slow scale token and the standard curve', () => {
    render(<ProgressBar value={40} />);
    const fill = screen.getByRole('progressbar').firstChild;
    expect(fill).toHaveClass('transition-[width]', 'duration-(--dur-slow)', 'ease-(--ease-out)');
    expect(fill.className).not.toMatch(/transition-all|duration-500/);
  });
});
