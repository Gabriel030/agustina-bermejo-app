import { describe, expect, it } from 'vitest';
import { screen, within } from '@testing-library/react';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PlanComparisonTable } from './PlanComparisonTable';

describe('PlanComparisonTable', () => {
  it('given rows with a today and a next value, when shown, then the difference is signed and missing values read as a dash', () => {
    renderWithProviders(
      <PlanComparisonTable
        caption="Comparación de prueba"
        rows={[
          { field: 'Materias del plan', today: 12, next: 14 },
          { field: 'Años de duración', today: 4, next: 4 },
          { field: 'Horas totales', today: null, next: 600 },
        ]}
      />,
    );

    const table = screen.getByRole('table', { name: 'Comparación de prueba' });
    const materiasRow = within(table).getByText('Materias del plan').closest('[role="row"]');
    expect(within(materiasRow).getByText('+2')).toBeInTheDocument();
    const yearsRow = within(table).getByText('Años de duración').closest('[role="row"]');
    expect(within(yearsRow).getByText('Sin cambio')).toBeInTheDocument();
    const hoursRow = within(table).getByText('Horas totales').closest('[role="row"]');
    expect(within(hoursRow).getAllByText('—')).toHaveLength(2);
  });

  it('given custom column labels, when shown, then the headers use them', () => {
    renderWithProviders(<PlanComparisonTable caption="Comparación" rows={[]} todayLabel="Vigente" nextLabel="Nueva" />);

    expect(screen.getByRole('columnheader', { name: 'Vigente' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Nueva' })).toBeInTheDocument();
  });
});
