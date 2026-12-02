import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { Badge } from './badge';

describe('Badge', () => {
  it.each(['neutral', 'accent', 'success', 'warning', 'danger'])('%s tone pairs an icon with its text and uses tone tokens', (tone) => {
    render(<Badge variant={tone}>Estado</Badge>);
    const badge = screen.getByText('Estado');
    expect(badge.querySelector('svg')).toHaveAttribute('aria-hidden', 'true');
    expect(badge).toHaveClass(`bg-tone-${tone}-bg`, `text-tone-${tone}-fg`);
  });

  it('keeps the legacy variants without an automatic icon', () => {
    render(<Badge variant="outline">Etiqueta</Badge>);
    expect(screen.getByText('Etiqueta').querySelector('svg')).toBeNull();
  });

  it('does not animate with transition-all', () => {
    render(<Badge>Etiqueta</Badge>);
    expect(screen.getByText('Etiqueta').className).not.toMatch(/transition-all/);
  });

  it('renders the single child when asChild is set', () => {
    render(<Badge asChild variant="success"><a href="/x">Ir</a></Badge>);
    expect(screen.getByRole('link', { name: 'Ir' })).toHaveAttribute('data-slot', 'badge');
  });
});
