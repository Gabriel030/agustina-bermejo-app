import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { RepeaterMark } from './RepeaterMark';
import { isRepeater } from '@/lib/repeater';

describe('RepeaterMark', () => {
  it('renders nothing for a first attempt', () => {
    const { container } = render(<RepeaterMark attemptNumber={1} />);
    expect(container).toBeEmptyDOMElement();
  });

  it('renders nothing when the attempt is not informed', () => {
    const { container } = render(<RepeaterMark attemptNumber={null} />);
    expect(container).toBeEmptyDOMElement();
  });

  it('names the attempt in the accessible label', () => {
    render(<RepeaterMark attemptNumber={3} />);
    expect(screen.getByRole('button', { name: 'Recursa la materia, 3.º intento. Ver detalle' })).toBeInTheDocument();
  });

  it('opens the detail on click and closes it with Escape', async () => {
    const user = userEvent.setup();
    render(<RepeaterMark attemptNumber={2} />);

    await user.click(screen.getByRole('button'));
    expect(await screen.findByText('2.º intento')).toBeInTheDocument();
    expect(screen.getByText('Recursa la materia')).toBeInTheDocument();

    await user.keyboard('{Escape}');
    expect(screen.queryByText('2.º intento')).not.toBeInTheDocument();
  });

  it('keeps the detail open when a click follows the hover', async () => {
    const user = userEvent.setup();
    render(<RepeaterMark attemptNumber={2} />);

    await user.hover(screen.getByRole('button'));
    expect(await screen.findByText('2.º intento')).toBeInTheDocument();
    await user.click(screen.getByRole('button'));

    expect(screen.getByText('2.º intento')).toBeInTheDocument();
  });

  it('treats only attempts above one as repeaters', () => {
    expect([undefined, null, 0, 1, 2, 5].map(isRepeater)).toEqual([false, false, false, false, true, true]);
  });
});
