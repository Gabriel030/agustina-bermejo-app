import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useChangeStaffRole() {
  const queryClient = useQueryClient();
  return useMutation({
    meta: { handlesOwnError: true },
    mutationFn: ({ personId, roles, reason }) => apiFetch(`/staff/${personId}/roles`, { method: 'PUT', body: JSON.stringify({ roles, reason }) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['personal'] }),
  });
}
