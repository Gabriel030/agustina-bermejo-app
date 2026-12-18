import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const INSTITUTES_KEY = ['platform', 'institutes'];

export function useInstitutes() {
  return useQuery({
    queryKey: INSTITUTES_KEY,
    queryFn: () => apiFetch('/platform/institutes'),
    retry: (failureCount, error) => error?.status !== 404 && failureCount < 2,
  });
}
