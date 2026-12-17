import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Buscador } from './Buscador';

describe('Buscador', () => {
  it('draws a magnifier next to a white search input and reports typed text', async () => {
    const onChange = vi.fn();
    const user = userEvent.setup();
    const { container } = render(<Buscador value="" onChange={onChange} ariaLabel="Buscar comisión" placeholder="Buscar comisión" />);

    expect(container.querySelector('svg.lucide-search')).not.toBeNull();
    const input = screen.getByRole('searchbox', { name: 'Buscar comisión' });
    expect(input).toHaveClass('bg-surface', 'dark:bg-surface');
    await user.type(input, 'a');

    expect(onChange).toHaveBeenCalledWith('a');
  });

  it('is short on desktop instead of stretching across the page', () => {
    const { container } = render(<Buscador value="" onChange={() => {}} ariaLabel="Buscar" />);

    expect(container.firstElementChild).toHaveClass('md:w-1/3', 'md:max-w-xs');
  });
});
