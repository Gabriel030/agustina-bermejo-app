import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { Stepper } from './Stepper';

const pasos = [
  { key: 'a', label: 'Cambios' },
  { key: 'b', label: 'Confirmar' },
  { key: 'c', label: 'Listo' },
];

describe('Stepper', () => {
  it('marks the current step with aria-current', () => {
    render(<Stepper pasos={pasos} pasoActual="b" />);
    expect(screen.getByRole('button', { name: /Confirmar/ })).toHaveAttribute('aria-current', 'step');
  });

  it('has no pop-in, pulse-ring, infinite loop or transition-all anywhere', () => {
    const { container } = render(<Stepper pasos={pasos} pasoActual="c" />);
    expect(container.innerHTML).not.toMatch(/pop-in|pulse-ring|infinite|transition-all|cubic-bezier/);
  });

  it('distinguishes the active step by tone and ring, not by animation', () => {
    const { container } = render(<Stepper pasos={pasos} pasoActual="b" />);
    const circles = container.querySelectorAll('button > div[aria-hidden="true"]');
    expect(circles[1]).toHaveClass('bg-primary', 'ring-4');
    expect(circles[0]).toHaveClass('bg-success');
  });

  it('animates the connector width with the slow token', () => {
    const { container } = render(<Stepper pasos={pasos} pasoActual="b" />);
    expect(container.querySelector('.bg-success.h-full')).toHaveClass('duration-(--dur-slow)', 'ease-(--ease-out)');
  });

  it('renders a compact single-line variant with the number beside the label', () => {
    const { container } = render(<Stepper pasos={pasos} pasoActual="a" compact />);
    expect(screen.getByRole('button', { name: /Cambios/ })).toHaveAttribute('aria-current', 'step');
    expect(container.querySelector('.ring-4')).toBeNull();
    expect(container.firstChild).toHaveClass('flex', 'items-center');
    expect(container.querySelectorAll('button')).toHaveLength(3);
  });

  it('draws the compact steps with the library Button and lets visited steps navigate', async () => {
    const onStepClick = vi.fn();
    const { container } = render(<Stepper pasos={pasos} pasoActual="b" pasosVisitados={['a', 'b']} onStepClick={onStepClick} compact />);
    container.querySelectorAll('button').forEach((node) => expect(node).toHaveAttribute('data-slot', 'button'));
    await userEvent.click(screen.getByRole('button', { name: /Cambios/ }));
    expect(onStepClick).toHaveBeenCalledWith('a');
    expect(screen.getByRole('button', { name: /Confirmar/ })).toBeDisabled();
  });
});
