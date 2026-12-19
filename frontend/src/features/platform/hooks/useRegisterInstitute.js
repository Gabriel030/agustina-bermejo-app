import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { INSTITUTES_KEY } from '@/features/platform/hooks/useInstitutes';

export function useRegisterInstitute() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (request) => apiFetch('/platform/institutes', { method: 'POST', body: JSON.stringify(request) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: INSTITUTES_KEY }),
  });
}
