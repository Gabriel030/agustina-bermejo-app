import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const INSTITUTE_HEALTH_KEY = ['platform', 'institutes', 'health'];

const REFRESH_INTERVAL_MS = 30000;

export function useInstituteHealth(instituteId) {
  return useQuery({
    queryKey: [...INSTITUTE_HEALTH_KEY, instituteId],
    queryFn: () => apiFetch(`/platform/institutes/${instituteId}/health`),
    refetchInterval: REFRESH_INTERVAL_MS,
  });
}
