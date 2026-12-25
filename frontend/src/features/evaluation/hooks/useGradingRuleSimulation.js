import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useGradingRuleSimulation(request, enabled) {
  return useQuery({
    queryKey: ['grading-rule-simulation', request],
    queryFn: () => apiFetch('/grading-rule-sets/simulations', { method: 'POST', body: JSON.stringify(request) }),
    enabled,
    placeholderData: enabled ? keepPreviousData : undefined,
  });
}
