import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function usePriceApproval(kind) {
  return useQuery({
    queryKey: ['price-approval', kind],
    queryFn: () => apiFetch(`/${kind}/price-approval`),
  });
}

export function usePriceStatus(kind, id, { enabled = true } = {}) {
  return useQuery({
    queryKey: ['price-status', kind, String(id)],
    queryFn: () => apiFetch(`/${kind}/${id}/price-status`),
    enabled: !!id && enabled,
  });
}
