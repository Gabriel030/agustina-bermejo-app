import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const NOT_FOUND = 404;

function pathOf(key) {
  return `/me/ui-state/${key}`;
}

function queryKeyOf(key) {
  return ['ui-state', key];
}

async function fetchSavedState(key) {
  try {
    const saved = await apiFetch(pathOf(key));
    return saved.value;
  } catch (error) {
    if (error.status === NOT_FOUND) return null;
    throw error;
  }
}

export function useUiState(key, { enabled = true } = {}) {
  return useQuery({ queryKey: queryKeyOf(key), queryFn: () => fetchSavedState(key), enabled });
}

export function useSaveUiState(key) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (value) => apiFetch(pathOf(key), { method: 'PUT', body: JSON.stringify({ value }) }),
    onSuccess: (saved) => queryClient.setQueryData(queryKeyOf(key), saved.value),
  });
}
