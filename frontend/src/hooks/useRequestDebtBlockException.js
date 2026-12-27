import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useRequestDebtBlockException() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ context, termId, reason }) =>
      apiFetch('/me/debt-block-exception-requests', { method: 'POST', body: JSON.stringify({ context, termId, reason }) }),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['me', 'debt-block-exception-requests'] }),
  });
}
