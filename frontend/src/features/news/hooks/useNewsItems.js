import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const NEWS_ITEMS_KEY = ['news-items'];

export function useNewsItems() {
  return useQuery({
    queryKey: NEWS_ITEMS_KEY,
    queryFn: () => apiFetch('/news-items'),
  });
}

function useNewsItemMutation(mutationFn) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSettled: () => {
      queryClient.invalidateQueries({ queryKey: NEWS_ITEMS_KEY });
      queryClient.invalidateQueries({ queryKey: ['me', 'news-items'] });
    },
  });
}

export function useCreateNewsItem() {
  return useNewsItemMutation((body) => apiFetch('/news-items', { method: 'POST', body: JSON.stringify(body) }));
}

export function useUpdateNewsItem() {
  return useNewsItemMutation(({ id, body }) => apiFetch(`/news-items/${id}`, { method: 'PUT', body: JSON.stringify(body) }));
}

export function useReorderNewsItems() {
  return useNewsItemMutation((ids) => apiFetch('/news-items/order', { method: 'PUT', body: JSON.stringify({ ids }) }));
}

export function usePublishNewsItem() {
  return useNewsItemMutation((id) => apiFetch(`/news-items/${id}/publish`, { method: 'POST' }));
}

export function useWithdrawNewsItem() {
  return useNewsItemMutation((id) => apiFetch(`/news-items/${id}/withdraw`, { method: 'POST' }));
}

export function useDeleteNewsItem() {
  return useNewsItemMutation((id) => apiFetch(`/news-items/${id}`, { method: 'DELETE' }));
}
