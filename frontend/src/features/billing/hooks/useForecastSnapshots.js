import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const SNAPSHOT_PAGE_SIZE = 12;

export function useForecastSnapshots({ currency, enabled = true }) {
  const params = new URLSearchParams({ page: '0', size: String(SNAPSHOT_PAGE_SIZE) });
  if (currency) params.set('currency', currency);
  return useQuery({
    queryKey: ['billing-forecast-snapshots', currency ?? null],
    queryFn: () => apiFetch(`/billing/forecast/snapshots?${params.toString()}`),
    enabled,
  });
}

export function useSaveForecastSnapshot() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body) => apiFetch('/billing/forecast/snapshots', { method: 'POST', body: JSON.stringify(body) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['billing-forecast-snapshots'] }),
  });
}
