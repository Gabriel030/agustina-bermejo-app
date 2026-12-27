import { useState } from 'react';
import { InstanceMetricChart } from '@/features/platform/components/InstanceMetricChart';
import { MetricsRangeBar } from '@/features/platform/components/MetricsRangeBar';
import { RoutesTrafficSection } from '@/features/platform/components/RoutesTrafficSection';
import { useMetricsWindow } from '@/features/platform/hooks/useMetricsWindow';
import { DEFAULT_RANGE_ID, METRIC_CHARTS, rangeOf } from '@/features/platform/lib/metricsView';

export function InstituteMetricsTab({ instituteId }) {
  const [rangeId, setRangeId] = useState(DEFAULT_RANGE_ID);
  const range = rangeOf(rangeId);
  const window = useMetricsWindow(range);

  return (
    <div className="flex flex-col gap-4">
      <MetricsRangeBar rangeId={rangeId} onChange={setRangeId} />
      <div className="grid gap-4 lg:grid-cols-2">
        {METRIC_CHARTS.map((chart) => (
          <InstanceMetricChart key={chart.id} chart={chart} instituteId={instituteId} window={window} range={range} />
        ))}
      </div>
      <RoutesTrafficSection instituteId={instituteId} window={window} />
    </div>
  );
}
