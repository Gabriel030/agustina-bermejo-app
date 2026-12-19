import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { INSTITUTES_KEY } from '@/features/platform/hooks/useInstitutes';

export function useRegenerateInstituteCredential(instituteId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (reason) =>
      apiFetch(`/platform/institutes/${instituteId}/credential/regeneration`, { method: 'POST', body: JSON.stringify({ reason }) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: INSTITUTES_KEY }),
  });
}
