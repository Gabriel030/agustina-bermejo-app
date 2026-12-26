import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const INSTITUTE_LAST_REPORT_KEY = ['platform', 'institutes', 'last-report'];

const REFRESH_INTERVAL_MS = 30000;

export function useInstituteLastReport(instituteId) {
  return useQuery({
    queryKey: [...INSTITUTE_LAST_REPORT_KEY, instituteId],
    queryFn: () => apiFetch(`/platform/institutes/${instituteId}/last-report`),
    refetchInterval: REFRESH_INTERVAL_MS,
  });
}
