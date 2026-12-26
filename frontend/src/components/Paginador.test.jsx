import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Paginador } from './Paginador';

describe('Paginador', () => {
  it('shows the Mostrando range with the standard page size', () => {
    render(<Paginador page={2} totalPages={5} onChange={vi.fn()} total={113} pageSize={25} />);

    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 26–50 de 113');
    expect(screen.getByText('Página 2 de 5')).toBeInTheDocument();
  });

  it('clamps the end of the range to the total on the last page', () => {
    render(<Paginador page={5} totalPages={5} onChange={vi.fn()} total={113} pageSize={25} />);

    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 101–113 de 113');
  });

  it('formats thousands the Argentine way', () => {
    render(<Paginador page={1} totalPages={80} onChange={vi.fn()} total={1980} pageSize={25} />);

    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 1–25 de 1.980');
  });

  it('keeps the legacy markup without total', () => {
    render(<Paginador page={1} totalPages={3} onChange={vi.fn()} />);

    expect(screen.queryByText(/Mostrando/)).not.toBeInTheDocument();
    expect(screen.getByText('Página 1 de 3')).toBeInTheDocument();
  });

  it('renders nothing for a single page', () => {
    const { container } = render(<Paginador page={1} totalPages={1} onChange={vi.fn()} total={10} pageSize={25} />);

    expect(container).toBeEmptyDOMElement();
  });

  it('asks for the previous and next pages', async () => {
    const onChange = vi.fn();
    const user = userEvent.setup();
    render(<Paginador page={2} totalPages={3} onChange={onChange} total={60} pageSize={25} />);

    await user.click(screen.getByRole('button', { name: /Anterior/ }));
    await user.click(screen.getByRole('button', { name: /Siguiente/ }));

    expect(onChange).toHaveBeenNthCalledWith(1, 1);
    expect(onChange).toHaveBeenNthCalledWith(2, 3);
  });

  it('stacks the summary above the buttons on mobile and splits them from sm up', () => {
    render(<Paginador page={1} totalPages={3} onChange={vi.fn()} total={60} pageSize={25} />);

    expect(screen.getByRole('status').parentElement).toHaveClass('flex-col', 'sm:flex-row', 'sm:justify-between', 'border-t');
  });

  it('names the counted unit in the summary when a noun is given', () => {
    render(<Paginador page={2} totalPages={3} onChange={vi.fn()} total={25} pageSize={10} rangeNoun="versiones" alwaysShowRange />);

    expect(screen.getByRole('status')).toHaveTextContent('Mostrando versiones 11–20 de 25');
  });
});
