import { useEffect, useMemo, useState } from 'react';
import { metricsWindowOf } from '@/features/platform/lib/metricsView';

const TICK_MS = 60000;

export function useMetricsWindow(range) {
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), TICK_MS);
    return () => clearInterval(timer);
  }, []);
  return useMemo(() => metricsWindowOf(range, now), [range, now]);
}
