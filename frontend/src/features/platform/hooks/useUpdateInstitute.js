import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { INSTITUTES_KEY } from '@/features/platform/hooks/useInstitutes';

export function useUpdateInstitute(instituteId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (request) => apiFetch(`/platform/institutes/${instituteId}`, { method: 'PUT', body: JSON.stringify(request) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: INSTITUTES_KEY }),
  });
}
