import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { STALE_TIME } from '@/api/cachePolicy';

export function useMyNewsItems() {
  return useQuery({
    queryKey: ['me', 'news-items'],
    queryFn: () => apiFetch('/me/news-items'),
    staleTime: STALE_TIME.MEDIUM,
  });
}
