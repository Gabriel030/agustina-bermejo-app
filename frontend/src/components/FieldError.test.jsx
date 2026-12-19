import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { FieldError } from './FieldError';

describe('FieldError', () => {
  it('announces the message as an alert with the given id', () => {
    render(<FieldError id="email-error">Ingresá un correo válido.</FieldError>);
    const alert = screen.getByRole('alert');
    expect(alert).toHaveTextContent('Ingresá un correo válido.');
    expect(alert).toHaveAttribute('id', 'email-error');
  });

  it('uses the danger color and the field-error text size by default', () => {
    render(<FieldError>Campo obligatorio.</FieldError>);
    expect(screen.getByRole('alert')).toHaveClass('text-size-12-5', 'text-danger');
  });

  it('lets the caller override the size and add layout classes without keeping both sizes', () => {
    render(<FieldError className="mt-1 text-size-13">Campo obligatorio.</FieldError>);
    const alert = screen.getByRole('alert');
    expect(alert).toHaveClass('mt-1', 'text-size-13', 'text-danger');
    expect(alert).not.toHaveClass('text-size-12-5');
  });

  it('renders nothing without a message', () => {
    const { container } = render(<FieldError id="x-error">{null}</FieldError>);
    expect(container).toBeEmptyDOMElement();
  });
});
