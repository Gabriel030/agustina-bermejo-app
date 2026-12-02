import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { Badge } from './badge';

describe('Badge', () => {
  it.each(['neutral', 'accent', 'success', 'warning', 'danger'])('%s tone uses tone tokens', (tone) => {
    render(<Badge variant={tone}>Estado</Badge>);
    expect(screen.getByText('Estado')).toHaveClass(`bg-tone-${tone}-bg`, `text-tone-${tone}-fg`);
  });

  it.each(['warning', 'danger'])('%s tone shows a decorative icon before the text', (tone) => {
    render(<Badge variant={tone}>Estado</Badge>);
    expect(screen.getByText('Estado').querySelector('svg')).toHaveAttribute('aria-hidden', 'true');
  });

  it.each(['neutral', 'accent', 'success'])('%s tone has no icon unless asked', (tone) => {
    render(<Badge variant={tone}>Estado</Badge>);
    expect(screen.getByText('Estado').querySelector('svg')).toBeNull();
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
