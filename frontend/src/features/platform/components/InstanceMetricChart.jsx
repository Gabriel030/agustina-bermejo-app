import { StatusPill } from '@/components/StatusPill';
import { TrendBarChart, TrendLineChart } from '@/components/charts';
import { useInstanceMetrics } from '@/features/platform/hooks/useInstanceMetrics';
import { chartRowsOf, stepText } from '@/features/platform/lib/metricsView';

const LONG_RANGE_ID = '30d';
const SHORT_RETENTION_INFO = 'Esta métrica solo se guarda 7 días: en el rango de 30 días el tramo anterior queda sin datos.';

const CHART_BY_KIND = { bar: TrendBarChart, line: TrendLineChart };

function seriesOf(chart) {
  return chart.series.map(({ metric, label, unit }) => ({ key: metric, label, unit }));
}

function hasShortRetention(seriesByMetric) {
  return Object.values(seriesByMetric).some((series) => !series.summarizedByHour);
}

function subtitleOf(chart, seriesByMetric) {
  const first = Object.values(seriesByMetric)[0];
  return first ? `${chart.subtitle} · ${stepText(first.stepSeconds)}` : chart.subtitle;
}

export function InstanceMetricChart({ chart, instituteId, timeWindow, range }) {
  const metrics = chart.series.map(({ metric }) => metric);
  const { seriesByMetric, isLoading, isError, refetch } = useInstanceMetrics(instituteId, metrics, timeWindow, range.stepSeconds);
  const Chart = CHART_BY_KIND[chart.kind];
  const rows = chartRowsOf(chart, seriesByMetric, range.id);
  const showRetentionInfo = range.id === LONG_RANGE_ID && hasShortRetention(seriesByMetric);

  return (
    <Chart
      title={chart.title}
      subtitle={subtitleOf(chart, seriesByMetric)}
      badge={chart.informative && <StatusPill tone="neutral" icon={null}>Informativo</StatusPill>}
      info={showRetentionInfo ? SHORT_RETENTION_INFO : undefined}
      ariaLabel={`${chart.title} en el rango elegido`}
      categoryLabel="Fecha y hora"
      data={rows}
      series={seriesOf(chart)}
      yDomain={chart.yDomain}
      goal={chart.goal}
      loading={isLoading}
      error={isError}
      onRetry={refetch}
      emptyTitle="Sin datos en este rango"
      emptyDescription={chart.emptyDescription ?? 'La instancia no reportó en este rango.'}
    />
  );
}
