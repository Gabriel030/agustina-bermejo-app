import { useState } from 'react';
import { Activity, TriangleAlert } from 'lucide-react';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { Notice } from '@/components/Notice';
import { InstanceMetricChart } from '@/features/platform/components/InstanceMetricChart';
import { MetricsRangeBar } from '@/features/platform/components/MetricsRangeBar';
import { RoutesTrafficSection } from '@/features/platform/components/RoutesTrafficSection';
import { useMetricsWindow } from '@/features/platform/hooks/useMetricsWindow';
import { DEFAULT_RANGE_ID, METRIC_CHARTS, rangeOf } from '@/features/platform/lib/metricsView';

const SILENT_STATES = ['OFFLINE', 'STALE'];

function NeverReported() {
  return (
    <Card className="p-12">
      <EmptyState icon={Activity} title="Sin métricas todavía" description="Aparecen después del primer reporte." />
    </Card>
  );
}

function MetricsDashboard({ instituteId, healthState }) {
  const [rangeId, setRangeId] = useState(DEFAULT_RANGE_ID);
  const range = rangeOf(rangeId);
  const timeWindow = useMetricsWindow(range);

  return (
    <div className="flex flex-col gap-4">
      <MetricsRangeBar rangeId={rangeId} onChange={setRangeId} />
      {SILENT_STATES.includes(healthState) && (
        <Notice tone="danger" icon={TriangleAlert} role="status">
          Hay un tramo sin datos al final: la instancia dejó de reportar. Los gráficos no inventan valores.
        </Notice>
      )}
      <div className="grid gap-4 lg:grid-cols-2">
        {METRIC_CHARTS.map((chart) => (
          <InstanceMetricChart key={chart.id} chart={chart} instituteId={instituteId} timeWindow={timeWindow} range={range} />
        ))}
      </div>
      <RoutesTrafficSection instituteId={instituteId} timeWindow={timeWindow} />
    </div>
  );
}

export function InstituteMetricsTab({ instituteId, healthState }) {
  if (healthState === 'NEVER') return <NeverReported />;
  return <MetricsDashboard instituteId={instituteId} healthState={healthState} />;
}
