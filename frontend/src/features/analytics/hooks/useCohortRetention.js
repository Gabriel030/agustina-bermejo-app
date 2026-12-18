import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { cohortRetentionQuery } from '@/features/analytics/lib/cohortRetention';

export function useCohortRetention(scope = {}) {
  const query = cohortRetentionQuery(scope);
  return useQuery({
    queryKey: ['analytics', 'cohort-retention', scope],
    queryFn: () => apiFetch(`/analytics/cohort-retention${query ? `?${query}` : ''}`),
    placeholderData: keepPreviousData,
  });
}
