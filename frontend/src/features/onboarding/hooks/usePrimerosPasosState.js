import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const PRIMEROS_PASOS_KEY = 'onboarding.primeros-pasos';
const QUERY_KEY = ['ui-state', PRIMEROS_PASOS_KEY];
const PATH = `/me/ui-state/${PRIMEROS_PASOS_KEY}`;
const NOT_FOUND = 404;

async function fetchSavedState() {
  try {
    const saved = await apiFetch(PATH);
    return saved.value;
  } catch (error) {
    if (error.status === NOT_FOUND) return null;
    throw error;
  }
}

export function usePrimerosPasosState({ enabled = true } = {}) {
  return useQuery({ queryKey: QUERY_KEY, queryFn: fetchSavedState, enabled });
}

export function useSavePrimerosPasosState() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (value) => apiFetch(PATH, { method: 'PUT', body: JSON.stringify({ value }) }),
    onSuccess: (saved) => queryClient.setQueryData(QUERY_KEY, saved.value),
  });
}
