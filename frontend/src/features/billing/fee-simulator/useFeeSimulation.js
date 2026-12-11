import { useMutation } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useFeeSimulation() {
  return useMutation({
    mutationFn: (payload) => apiFetch('/fee-simulations', { method: 'POST', body: JSON.stringify(payload) }),
  });
}
