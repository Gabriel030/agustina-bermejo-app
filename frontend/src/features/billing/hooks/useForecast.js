import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const FORECAST_MONTHS = 12;

export function forecastKey({ currency, programId, courseId }, { moraPercent, dropPercentYear, increasePercent, increaseFrom }) {
  return ['billing-forecast', currency ?? null, programId ?? null, courseId ?? null, moraPercent, dropPercentYear, increasePercent, increaseFrom];
}

const SCOPE_KEY_LENGTH = 4;

function sameScope(previousKey, nextKey) {
  return previousKey?.slice(0, SCOPE_KEY_LENGTH).every((part, index) => part === nextKey[index]) ?? false;
}

export function useForecast(scope, assumptions) {
  const { currency, programId, courseId, enabled = true } = scope;
  const params = new URLSearchParams({
    months: String(FORECAST_MONTHS),
    moraPercent: String(assumptions.moraPercent),
    dropPercentYear: String(assumptions.dropPercentYear),
    increasePercent: String(assumptions.increasePercent),
    increaseFrom: assumptions.increaseFrom,
  });
  if (currency) params.set('currency', currency);
  if (programId) params.set('programId', programId);
  if (courseId) params.set('courseId', courseId);
  const queryKey = forecastKey(scope, assumptions);
  return useQuery({
    queryKey,
    queryFn: () => apiFetch(`/billing/forecast?${params.toString()}`),
    enabled,
    placeholderData: (previous, previousQuery) => (sameScope(previousQuery?.queryKey, queryKey) ? previous : undefined),
  });
}
