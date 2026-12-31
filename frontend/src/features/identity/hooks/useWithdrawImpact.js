import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useWithdrawImpact({ personId, enabled }) {
  return useQuery({
    queryKey: ['staff', 'withdraw-impact', personId],
    queryFn: () => apiFetch(`/staff/${personId}/withdraw-impact`),
    enabled: Boolean(enabled && personId),
    staleTime: 0,
    retry: false,
  });
}
