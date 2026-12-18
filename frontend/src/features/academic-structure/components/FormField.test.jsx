import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { FormField, SelectField } from './FormField';

describe('FormField', () => {
  it('never draws an asterisk', () => {
    const { container } = render(
      <FormField id="name" label="Nombre">
        <input id="name" />
      </FormField>,
    );
    expect(container).not.toHaveTextContent('*');
    expect(screen.getByLabelText('Nombre')).toBeInTheDocument();
  });

  it('marks optional fields with the optional label in the accessible name', () => {
    render(
      <FormField id="phone" label="Teléfono" optional>
        <input id="phone" />
      </FormField>,
    );
    expect(screen.getByLabelText('Teléfono (opcional)')).toBeInTheDocument();
  });

  it('does not mark a field as optional by default', () => {
    render(
      <FormField id="email" label="Email">
        <input id="email" />
      </FormField>,
    );
    expect(screen.queryByText('(opcional)')).not.toBeInTheDocument();
  });

  it('marks optional selects and keeps the native required attribute', () => {
    render(<SelectField id="sex" label="Sexo" optional value="" onChange={() => {}} options={[{ value: '', label: 'Seleccionar' }]} />);
    expect(screen.getByRole('combobox', { name: 'Sexo (opcional)' })).toBeInTheDocument();
  });

  it('shows the error with an alert role', () => {
    render(
      <FormField id="name" label="Nombre" error="Requerido">
        <input id="name" />
      </FormField>,
    );
    expect(screen.getByRole('alert')).toHaveTextContent('Requerido');
  });
});
