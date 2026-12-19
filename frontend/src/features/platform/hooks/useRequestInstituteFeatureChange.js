import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { INSTITUTES_KEY } from '@/features/platform/hooks/useInstitutes';

export function useRequestInstituteFeatureChange(instituteId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ code, enabled, reason }) =>
      apiFetch(`/platform/institutes/${instituteId}/features/${code}`, { method: 'PUT', body: JSON.stringify({ enabled, reason }) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: INSTITUTES_KEY }),
  });
}
