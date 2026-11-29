import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useChangeStaffRole() {
  const queryClient = useQueryClient();
  return useMutation({
    meta: { handlesOwnError: true },
    mutationFn: ({ personId, role, reason }) => apiFetch(`/staff/${personId}/role`, { method: 'PUT', body: JSON.stringify({ role, reason }) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['personal'] }),
  });
}
