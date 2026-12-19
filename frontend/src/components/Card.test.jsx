import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { Card } from './Card';

describe('Card', () => {
  it('uses card radius and surface tokens', () => {
    render(<Card data-testid="card" />);
    expect(screen.getByTestId('card')).toHaveClass('rounded-card', 'bg-surface', 'shadow-card');
  });

  it('interactive variant changes border color on hover without lifting', () => {
    render(<Card data-testid="card" interactive />);
    expect(screen.getByTestId('card')).toHaveClass('hover:border-primary/40');
    expect(screen.getByTestId('card').className).not.toContain('translate');
  });

  it('does not set an inline box shadow', () => {
    render(<Card data-testid="card" />);
    expect(screen.getByTestId('card').style.boxShadow).toBe('');
  });

  it('renders a div by default', () => {
    render(<Card data-testid="card" />);
    expect(screen.getByTestId('card').tagName).toBe('DIV');
  });

  it('renders the element given in as and keeps the surface classes', () => {
    render(<Card as="section" aria-label="Resumen" className="p-4" />);
    const section = screen.getByRole('region', { name: 'Resumen' });
    expect(section.tagName).toBe('SECTION');
    expect(section).toHaveClass('rounded-card', 'bg-surface', 'p-4');
  });
});
