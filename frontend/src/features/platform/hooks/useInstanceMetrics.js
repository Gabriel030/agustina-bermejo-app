import { keepPreviousData, useQueries } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const INSTANCE_METRICS_KEY = ['platform', 'institutes', 'metrics'];

const REFRESH_INTERVAL_MS = 60000;

function metricPath(instituteId, metric, timeWindow, stepSeconds) {
  const params = new URLSearchParams({ metric, from: timeWindow.from, to: timeWindow.to, step: String(stepSeconds) });
  return `/platform/institutes/${instituteId}/metrics?${params}`;
}

function combineSeries(results, metrics) {
  const seriesByMetric = {};
  metrics.forEach((metric, index) => {
    if (results[index].data) seriesByMetric[metric] = results[index].data;
  });
  return {
    seriesByMetric,
    isLoading: results.some((result) => result.isLoading),
    isError: results.some((result) => result.isError),
    error: results.find((result) => result.isError)?.error,
    refetch: () => results.forEach((result) => result.refetch()),
  };
}

export function useInstanceMetrics(instituteId, metrics, timeWindow, stepSeconds) {
  return useQueries({
    queries: metrics.map((metric) => ({
      queryKey: [...INSTANCE_METRICS_KEY, instituteId, metric, timeWindow.from, timeWindow.to, stepSeconds],
      queryFn: () => apiFetch(metricPath(instituteId, metric, timeWindow, stepSeconds)),
      placeholderData: keepPreviousData,
      refetchInterval: REFRESH_INTERVAL_MS,
    })),
    combine: (results) => combineSeries(results, metrics),
  });
}
