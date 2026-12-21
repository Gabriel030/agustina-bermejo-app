import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { combinedRiskQuery } from '@/features/analytics/lib/combinedRisk';

export function useCombinedRisk(scope = {}) {
  return useQuery({
    queryKey: ['analytics', 'combined-risk', scope],
    queryFn: () => apiFetch(`/analytics/combined-risk?${combinedRiskQuery(scope)}`),
    placeholderData: keepPreviousData,
  });
}
