import { useMemo } from 'react';
import { TrendBarChart } from '@/components/charts';
import { StatusPill } from '@/components/StatusPill';
import { useMonthlyMetric } from '@/features/billing/hooks/useMonthlyMetric';
import { formatShortMonth } from './dashboardMetrics';

const EMPTY = [];
const ROW_HEIGHT = 40;
const MIN_HEIGHT = 120;

export function CollectionsBarPanel({ panel, filters, month, programNames }) {
  const query = useMonthlyMetric(panel.id, { ...filters, from: month, to: month });
  const metric = query.data;
  const unavailable = metric && !metric.available ? panel.unavailableText : undefined;
  const rows = useMemo(() => (metric?.available ? panel.build(metric, month, programNames) : EMPTY), [panel, metric, month, programNames]);
  const series = useMemo(() => [{ key: 'value', label: panel.seriesLabel, unit: panel.unit }], [panel]);

  return (
    <TrendBarChart
      title={panel.title}
      subtitle={panel.subtitle}
      info={panel.info}
      ariaLabel={`${panel.title}, ${formatShortMonth(month)}`}
      badge={<StatusPill tone="neutral">Mes: {formatShortMonth(month)}</StatusPill>}
      orientation="horizontal"
      valueLabels
      domainMax={panel.domainMax}
      valueLabelFormatter={panel.valueLabel}
      rowColor={(row) => row.color}
      categoryLabel={panel.categoryLabel}
      data={rows}
      series={series}
      loading={query.isLoading}
      error={query.isError}
      onRetry={() => query.refetch()}
      unavailableText={unavailable}
      emptyTitle={panel.emptyTitle}
      emptyDescription={panel.emptyDescription}
      height={Math.max(MIN_HEIGHT, rows.length * ROW_HEIGHT + 16)}
    />
  );
}
