import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const MIN_QUERY_LENGTH = 2;
const RESULTS_GC_TIME_MS = 30_000;

export function usePeopleSearch(term) {
  const trimmed = term.trim();
  return useQuery({
    queryKey: ['people-search', 'results', trimmed],
    queryFn: ({ signal }) => apiFetch(`/people/search?q=${encodeURIComponent(trimmed)}`, { signal }),
    enabled: trimmed.length >= MIN_QUERY_LENGTH,
    staleTime: 0,
    gcTime: RESULTS_GC_TIME_MS,
  });
}
