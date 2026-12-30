import { cloneElement } from 'react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ComposedTrendChart } from './ComposedTrendChart';
import { StackedBarChart } from './StackedBarChart';
import { TrendLineChart } from './TrendLineChart';
import { TrendBarChart } from './TrendBarChart';
import { detectCurrency, formatChartValue, normalizeChartData, numericValue } from './chartFormat';

vi.mock('recharts', async (importOriginal) => {
  const original = await importOriginal();
  return {
    ...original,
    ResponsiveContainer: ({ children }) => cloneElement(children, { width: 640, height: 260 }),
  };
});

const originalMatchMedia = window.matchMedia;

beforeEach(() => {
  window.matchMedia = () => ({ matches: true, addEventListener() {}, removeEventListener() {} });
});

afterEach(() => {
  window.matchMedia = originalMatchMedia;
});

const EXPECTED_LEFT = ['$0', '$50k', '$100k', '$150k', '$200k'];
const EXPECTED_RIGHT = ['0%', '3%', '6%', '9%', '12%'];
const normalize = (text) => text.replace(/\s/g, ' ');
const money = (amount) => ({ amount, currency: 'ARS' });

const data = [
  { label: 'feb 26', invoices: 38, amount: money('380000.00'), onTime: 80 },
  { label: 'mar 26', invoices: 40, amount: money('1234.56'), onTime: null },
];
const series = [
  { key: 'invoices', label: 'Facturas', unit: 'count' },
  { key: 'amount', label: 'Monto emitido', unit: 'money', type: 'line', axis: 'right' },
];

function yAxes(container) {
  return [...container.querySelectorAll('.recharts-yAxis-tick-labels')].map((axis) =>
    [...axis.querySelectorAll('text')].map((node) => node.textContent.replace(/\s/g, '').toLowerCase()),
  );
}

describe('chart data contract (Money or numbers)', () => {
  it('reads the amount of a Money and the number itself', () => {
    expect(numericValue(money('1234.56'))).toBe(1234.56);
    expect(numericValue(12)).toBe(12);
    expect(numericValue(null)).toBeNull();
  });

  it('formats a Money with its own currency and ignores the unit hint', () => {
    expect(normalize(formatChartValue({ amount: '10.00', currency: 'USD' }, { unit: 'count' }))).toMatch(/US\$\s?10/);
  });

  it('normalizes Money cells of the chart series and keeps the originals untouched', () => {
    const rows = normalizeChartData(data, series);
    expect(rows[0].amount).toBe(380000);
    expect(data[0].amount).toEqual(money('380000.00'));
    expect(detectCurrency(data, series)).toBe('ARS');
  });
});

describe('ComposedTrendChart real render', () => {
  it('draws bars and a line, with compact money on the secondary axis and counts on the primary one', () => {
    const { container } = render(<ComposedTrendChart title="Emisión" data={data} series={series} />);

    expect(container.querySelectorAll('.recharts-bar-rectangle').length).toBeGreaterThan(0);
    expect(container.querySelector('.recharts-line')).not.toBeNull();
    const [left, right] = yAxes(container);
    expect(yAxes(container)).toHaveLength(2);
    expect(left.length).toBeGreaterThan(0);
    expect(left.every((text) => /^\d+$/.test(text))).toBe(true);
    expect(right.some((text) => /\$/.test(text) && /mil|k|K/i.test(text))).toBe(true);
  });

  it('puts percentages on the secondary axis next to money on the primary one', () => {
    const mixed = [
      { label: 'feb 26', foregone: money('200000.00'), percent: 10 },
      { label: 'mar 26', foregone: money('100000.00'), percent: 5 },
    ];
    const { container } = render(
      <ComposedTrendChart
        title="Descuentos"
        data={mixed}
        series={[
          { key: 'foregone', label: 'Resignado', unit: 'money' },
          { key: 'percent', label: '% sobre el bruto', unit: 'percent', type: 'line', axis: 'right' },
        ]}
      />,
    );

    const [left, right] = yAxes(container);
    expect(left).toEqual(EXPECTED_LEFT);
    expect(right).toEqual(EXPECTED_RIGHT);
  });

  it('draws the goal line and extends the axis so a goal above the data stays visible', () => {
    const low = [
      { label: 'feb 26', onTime: 40 },
      { label: 'mar 26', onTime: 50 },
    ];
    const { container } = render(
      <ComposedTrendChart
        title="Pago a término"
        data={low}
        series={[{ key: 'onTime', label: 'A término', unit: 'percent', type: 'line' }]}
        goal={{ value: 85, label: 'Meta 85 %', axis: 'left' }}
      />,
    );

    expect(container.querySelector('.recharts-reference-line')).not.toBeNull();
    expect(container.textContent).toContain('Meta 85 %');
    const ticks = yAxes(container)[0].map((text) => Number.parseFloat(text));
    expect(Math.max(...ticks)).toBeGreaterThanOrEqual(85);
  });

  it('draws nothing for a goal that is not configured', () => {
    const { container } = render(
      <ComposedTrendChart title="Pago a término" data={data} series={[series[0]]} goal={undefined} />,
    );
    expect(container.querySelector('.recharts-reference-line')).toBeNull();
  });
});

describe('chart table and drill-down', () => {
  it('shows Money values formatted in the table', async () => {
    render(<ComposedTrendChart title="Emisión" data={data} series={series} />);

    await userEvent.click(screen.getByRole('button', { name: 'Ver como tabla' }));

    expect(normalize(screen.getByText(/1\.234,56/).textContent)).toBe('$ 1.234,56');
    expect(normalize(screen.getByText(/380\.000/).textContent)).toBe('$ 380.000');
  });

  it('opens a month from the table with the keyboard', async () => {
    const onCategoryClick = vi.fn();
    render(<ComposedTrendChart title="Emisión" data={data} series={series} onCategoryClick={onCategoryClick} openLabel="Abrir Corridas" />);

    await userEvent.click(screen.getByRole('button', { name: 'Ver como tabla' }));
    const open = screen.getByRole('button', { name: 'Abrir Corridas: mar 26' });
    open.focus();
    await userEvent.keyboard('{Enter}');

    expect(onCategoryClick).toHaveBeenCalledWith(expect.objectContaining({ label: 'mar 26' }));
  });

  it('offers no open button when nobody handles the drill-down', async () => {
    render(<ComposedTrendChart title="Emisión" data={data} series={series} />);
    await userEvent.click(screen.getByRole('button', { name: 'Ver como tabla' }));
    expect(within(screen.getByRole('table')).queryByRole('button')).not.toBeInTheDocument();
  });

  it('shows the long-title header with the table button reachable by name', () => {
    render(
      <ComposedTrendChart
        title="Comprobantes de transferencia subidos por resultado y revisados"
        subtitle="Subidos por resultado y días hábiles de revisión"
        data={data}
        series={series}
      />,
    );
    expect(screen.getByRole('button', { name: 'Ver como tabla' })).toBeInTheDocument();
  });

  it('renders the unavailable and error states with retry', async () => {
    const onRetry = vi.fn();
    const { rerender } = render(<ComposedTrendChart title="Recargos" data={[]} series={series} unavailableText="Disponible cuando esté la mora" />);
    expect(screen.getByText('Disponible cuando esté la mora')).toBeInTheDocument();

    rerender(<ComposedTrendChart title="Recargos" data={[]} series={series} error onRetry={onRetry} />);
    await userEvent.click(screen.getByRole('button', { name: 'Reintentar' }));
    expect(onRetry).toHaveBeenCalled();
  });
});

describe('TrendBarChart horizontal orientation', () => {
  const rows = [
    { label: 'Tecnicatura en Programación', percent: 92 },
    { label: 'Tecnicatura en Enfermería', percent: 63 },
  ];
  const bars = [{ key: 'percent', label: 'Pago a término', unit: 'percent' }];

  it('draws one horizontal bar per row with the category names on the vertical axis and value labels', () => {
    const { container } = render(
      <TrendBarChart title="Pago a término por carrera" orientation="horizontal" valueLabels domainMax={100} data={rows} series={bars} />,
    );

    expect(container.querySelectorAll('.recharts-bar-rectangle')).toHaveLength(2);
    const [categories] = [...container.querySelectorAll('.recharts-yAxis-tick-labels')].map((axis) => [...axis.querySelectorAll('text')].map((node) => node.textContent));
    expect(categories).toEqual(['Tecnicatura en Programación', 'Tecnicatura en Enfermería'].map((name) => (name.length > 22 ? `${name.slice(0, 21)}…` : name)));
    expect(container.textContent).toContain('92 %');
    expect(container.textContent).toContain('63 %');
  });

  it('paints each bar with the color returned by rowColor and lists the full names in the table view', async () => {
    const { container } = render(
      <TrendBarChart
        title="Pago a término por carrera"
        orientation="horizontal"
        valueLabels
        rowColor={(row) => (row.percent < 70 ? 'rgb(1, 2, 3)' : undefined)}
        data={rows}
        series={bars}
      />,
    );

    const fills = [...container.querySelectorAll('.recharts-bar-rectangle path')].map((node) => node.getAttribute('fill'));
    expect(fills).toContain('rgb(1, 2, 3)');
    await userEvent.click(screen.getByRole('button', { name: 'Ver como tabla' }));
    expect(screen.getByRole('cell', { name: 'Tecnicatura en Programación' })).toBeInTheDocument();
  });

  it('fills a hatched series with its own stripe pattern and keeps solid series with their color', () => {
    const layers = [
      { label: 'ene 27', paid: 100, projected: 50 },
      { label: 'feb 27', paid: 0, projected: 80 },
    ];
    const { container } = render(
      <StackedBarChart
        title="Proyección"
        data={layers}
        series={[
          { key: 'paid', label: 'Cobrado', unit: 'money' },
          { key: 'projected', label: 'Proyectado', unit: 'money', pattern: 'hatch' },
        ]}
      />,
    );

    const pattern = container.querySelector('pattern');
    expect(pattern).not.toBeNull();
    const fills = [...container.querySelectorAll('.recharts-bar-rectangle path')].map((node) => node.getAttribute('fill'));
    expect(fills).toContain(`url(#${pattern.id})`);
    expect(fills.some((fill) => !fill.startsWith('url(#'))).toBe(true);
  });

  it('hides and shows a layer from the toggleable legend and says which one is off', async () => {
    const layers = [
      { label: 'ene 27', paid: 100, projected: 50 },
      { label: 'feb 27', paid: 40, projected: 80 },
    ];
    const { container } = render(
      <StackedBarChart
        title="Proyección"
        toggleableLegend
        data={layers}
        series={[
          { key: 'paid', label: 'Cobrado', unit: 'money' },
          { key: 'projected', label: 'Proyectado', unit: 'money', pattern: 'hatch' },
        ]}
      />,
    );
    expect(container.querySelectorAll('.recharts-bar-rectangle')).toHaveLength(4);

    const projected = screen.getByRole('button', { name: 'Proyectado' });
    expect(projected).toHaveAttribute('aria-pressed', 'true');
    await userEvent.click(projected);

    expect(projected).toHaveAttribute('aria-pressed', 'false');
    expect(container.querySelectorAll('.recharts-bar-rectangle')).toHaveLength(2);
    await userEvent.click(projected);
    expect(container.querySelectorAll('.recharts-bar-rectangle')).toHaveLength(4);
  });

  it('keeps the last visible layer on so the toggleable legend never empties the chart', async () => {
    render(
      <StackedBarChart
        title="Proyección"
        toggleableLegend
        data={[{ label: 'ene 27', paid: 100, projected: 50 }]}
        series={[
          { key: 'paid', label: 'Cobrado', unit: 'money' },
          { key: 'projected', label: 'Proyectado', unit: 'money', pattern: 'hatch' },
        ]}
      />,
    );

    await userEvent.click(screen.getByRole('button', { name: 'Proyectado' }));

    expect(screen.getByRole('button', { name: 'Cobrado' })).toBeDisabled();
  });

  it('starts on the table view when asked to and can switch back to the chart', async () => {
    render(<TrendBarChart title="Posibles" defaultTable data={rows} series={bars} />);

    expect(screen.getByRole('cell', { name: 'Tecnicatura en Programación' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Ver como gráfico' })).toBeInTheDocument();
  });
});

describe('TrendLineChart fixed vertical domain', () => {
  it('keeps the axis from 0 to 100 when the data stays low', () => {
    const low = [
      { label: '10:00', cpu: 4 },
      { label: '10:05', cpu: 9 },
    ];
    const { container } = render(<TrendLineChart title='CPU' data={low} series={[{ key: 'cpu', label: 'CPU', unit: 'percent' }]} yDomain={[0, 100]} />);

    const ticks = yAxes(container)[0].map((text) => Number.parseFloat(text));
    expect(Math.min(...ticks)).toBe(0);
    expect(Math.max(...ticks)).toBe(100);
  });

  it('lets the axis follow the data without a fixed domain', () => {
    const low = [
      { label: '10:00', cpu: 4 },
      { label: '10:05', cpu: 9 },
    ];
    const { container } = render(<TrendLineChart title='CPU' data={low} series={[{ key: 'cpu', label: 'CPU', unit: 'percent' }]} />);

    const ticks = yAxes(container)[0].map((text) => Number.parseFloat(text));
    expect(Math.max(...ticks)).toBeLessThan(100);
  });
});

describe('system units', () => {
  it('formats milliseconds and megabytes', () => {
    expect(normalize(formatChartValue(240, { unit: 'milliseconds' }))).toBe('240 ms');
    expect(normalize(formatChartValue(700.4, { unit: 'megabytes' }))).toBe('700,4 MB');
    expect(formatChartValue(null, { unit: 'milliseconds' })).toBe('—');
  });
});
