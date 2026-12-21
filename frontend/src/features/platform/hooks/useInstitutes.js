import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const INSTITUTES_KEY = ['platform', 'institutes'];

export function useInstitutes(environment) {
  const path = environment ? `/platform/institutes?environment=${environment}` : '/platform/institutes';
  return useQuery({
    queryKey: [...INSTITUTES_KEY, environment ?? null],
    queryFn: () => apiFetch(path),
    retry: (failureCount, error) => error?.status !== 404 && failureCount < 2,
  });
}
