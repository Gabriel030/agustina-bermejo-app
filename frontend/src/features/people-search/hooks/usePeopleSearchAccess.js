import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const ACCESS_STALE_TIME_MS = 60_000;

export function usePeopleSearchAccess() {
  const query = useQuery({
    queryKey: ['people-search', 'access'],
    queryFn: () => apiFetch('/me/people-search-access'),
    staleTime: ACCESS_STALE_TIME_MS,
  });
  const access = query.data;
  return { canSearch: Boolean(access?.students || access?.prospects || access?.staff) };
}
