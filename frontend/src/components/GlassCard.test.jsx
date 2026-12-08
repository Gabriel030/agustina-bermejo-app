import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { GlassCard } from './GlassCard';

describe('GlassCard', () => {
  it('uses card radius and surface tokens', () => {
    render(<GlassCard data-testid="card" />);
    expect(screen.getByTestId('card')).toHaveClass('rounded-card', 'bg-surface', 'shadow-card');
  });

  it('interactive variant changes border color on hover without lifting', () => {
    render(<GlassCard data-testid="card" interactive />);
    expect(screen.getByTestId('card')).toHaveClass('hover:border-primary/40');
    expect(screen.getByTestId('card').className).not.toContain('translate');
  });

  it('does not set an inline box shadow', () => {
    render(<GlassCard data-testid="card" />);
    expect(screen.getByTestId('card').style.boxShadow).toBe('');
  });
});
