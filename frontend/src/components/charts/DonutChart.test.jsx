import { cloneElement } from 'react';
import { describe, expect, it, vi } from 'vitest';
import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { DonutChart } from './DonutChart';

vi.mock('recharts', async (importOriginal) => {
  const original = await importOriginal();
  return { ...original, ResponsiveContainer: ({ children }) => cloneElement(children, { width: 640, height: 260 }) };
});

const slices = [
  { key: 'approved', label: 'Aprobados', value: 100, color: 'var(--success)' },
  { key: 'rejected', label: 'Rechazados', value: 20, color: 'var(--danger)' },
];
const monthlyRows = [
  { label: 'nov 26', approved: 90, rejected: 10 },
  { label: 'dic 26', approved: 100, rejected: 20 },
];
const tableSeries = [
  { key: 'approved', label: 'Aprobados', unit: 'count' },
  { key: 'rejected', label: 'Rechazados', unit: 'count' },
];

function renderDonut(props = {}) {
  return render(
    <DonutChart
      title="Comprobantes"
      ariaLabel="Comprobantes de transferencia"
      slices={slices}
      centerLabel="Subidos"
      centerValue={120}
      unit="count"
      tableData={monthlyRows}
      tableSeries={tableSeries}
      categoryLabel="Mes"
      {...props}
    />,
  );
}

describe('DonutChart', () => {
  it('shows the center total and the amount of each slice in the legend', () => {
    renderDonut();

    expect(screen.getByText('Subidos')).toBeInTheDocument();
    expect(screen.getByText('120')).toBeInTheDocument();
    expect(screen.getByText('Aprobados').closest('li')).toHaveTextContent('100');
  });

  it('shows the monthly rows in the table view instead of the donut', async () => {
    renderDonut();

    await userEvent.click(screen.getByRole('button', { name: 'Ver como tabla' }));

    const table = screen.getByRole('table');
    expect(within(table).getByText('dic 26')).toBeInTheDocument();
    expect(within(table).getByRole('columnheader', { name: 'Rechazados' })).toBeInTheDocument();
  });

  it('shows the empty state and no donut when there are no slices', () => {
    renderDonut({ slices: [], tableData: [] });

    expect(screen.getByText('Sin datos para mostrar')).toBeInTheDocument();
    expect(screen.queryByText('Subidos')).not.toBeInTheDocument();
  });
});
