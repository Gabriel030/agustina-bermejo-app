import { useMemo } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { DonutChart } from '@/components/charts';
import { StatusPill } from '@/components/StatusPill';
import { useMonthlyMetric } from '@/features/billing/hooks/useMonthlyMetric';
import { formatShortMonth } from './dashboardMetrics';
import { IndicatorTiles } from './IndicatorTiles';
import { PartialBadge } from './MetricPanel';

const EMPTY = [];

export function SnapshotDonutPanel({ panel, filters, month }) {
  const query = useMonthlyMetric(panel.id, filters, panel.basePath);
  const metric = query.data;
  const unavailable = metric && !metric.available ? panel.unavailableText : undefined;
  const built = useMemo(() => (metric?.available ? panel.build(metric, month) : null), [panel, metric, month]);
  const navigate = useNavigate();
  const rolePrefix = useLocation().pathname.split('/')[1];
  const drilldown = panel.drilldown;

  return (
    <DonutChart
      title={panel.title}
      subtitle={panel.subtitle}
      info={panel.info}
      ariaLabel={`${panel.title}, ${formatShortMonth(month)}`}
      badge={
        <>
          <StatusPill tone="neutral">Mes: {formatShortMonth(month)}</StatusPill>
          {metric?.partial && <PartialBadge />}
        </>
      }
      slices={built?.slices ?? EMPTY}
      centerLabel={panel.centerLabel}
      centerValue={built?.centerValue}
      unit={panel.unit}
      currency={built?.currency}
      tableData={built?.rows ?? EMPTY}
      tableSeries={built?.tableSeries}
      categoryLabel="Mes"
      summary={built?.summary && <IndicatorTiles tiles={built.summary} />}
      loading={query.isLoading}
      error={query.isError}
      onRetry={() => query.refetch()}
      unavailableText={unavailable}
      emptyTitle={panel.emptyTitle}
      emptyDescription={panel.emptyDescription}
      onRowOpen={drilldown ? () => navigate(`/${rolePrefix}/${drilldown.path}`) : undefined}
      openLabel={drilldown?.label}
    />
  );
}
