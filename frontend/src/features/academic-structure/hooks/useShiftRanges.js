import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const SHIFT_RANGES_KEY = ['shift-ranges'];

export function useShiftRanges() {
  return useQuery({ queryKey: SHIFT_RANGES_KEY, queryFn: () => apiFetch('/shift-ranges') });
}

export function useSaveShiftRanges() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (ranges) => apiFetch('/shift-ranges', { method: 'PUT', body: JSON.stringify({ ranges }) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: SHIFT_RANGES_KEY }),
  });
}
