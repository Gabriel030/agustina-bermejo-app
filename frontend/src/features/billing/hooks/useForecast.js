import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const FORECAST_MONTHS = 12;
export const CEILING_ASSUMPTIONS = { moraPercent: 0, dropPercent: 0, scheduledIncreases: true };

export function forecastKey({ currency, programId, courseId }, { moraPercent, dropPercent, scheduledIncreases }) {
  return ['billing-forecast', currency ?? null, programId ?? null, courseId ?? null, moraPercent, dropPercent, scheduledIncreases];
}

export function useForecast(scope, assumptions) {
  const { currency, programId, courseId, enabled = true } = scope;
  const params = new URLSearchParams({
    months: String(FORECAST_MONTHS),
    moraPercent: String(assumptions.moraPercent),
    dropPercent: String(assumptions.dropPercent),
    scheduledIncreases: String(assumptions.scheduledIncreases),
  });
  if (currency) params.set('currency', currency);
  if (programId) params.set('programId', programId);
  if (courseId) params.set('courseId', courseId);
  return useQuery({
    queryKey: forecastKey(scope, assumptions),
    queryFn: () => apiFetch(`/billing/forecast?${params.toString()}`),
    enabled,
    placeholderData: (previous) => previous,
  });
}
