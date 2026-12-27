import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const PLATFORM_OVERVIEW_KEY = ['platform', 'overview'];

const REFRESH_INTERVAL_MS = 30000;

export function usePlatformOverview(environment) {
  return useQuery({
    queryKey: [...PLATFORM_OVERVIEW_KEY, environment],
    queryFn: () => apiFetch(`/platform/overview?environment=${environment}`),
    refetchInterval: REFRESH_INTERVAL_MS,
  });
}
