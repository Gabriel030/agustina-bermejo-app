import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const INSTANCE_ROUTES_KEY = ['platform', 'institutes', 'routes'];

const REFRESH_INTERVAL_MS = 60000;
const ROUTES_LIMIT = 20;

export function useInstanceRoutes(instituteId, window, sort) {
  const params = new URLSearchParams({ from: window.from, to: window.to, sort, limit: String(ROUTES_LIMIT) });
  return useQuery({
    queryKey: [...INSTANCE_ROUTES_KEY, instituteId, window.from, window.to, sort],
    queryFn: () => apiFetch(`/platform/institutes/${instituteId}/routes?${params}`),
    placeholderData: keepPreviousData,
    refetchInterval: REFRESH_INTERVAL_MS,
  });
}
