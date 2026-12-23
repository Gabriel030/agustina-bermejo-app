import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const POLL_WHILE_PENDING_MS = 30_000;

export const instituteBrandingKey = (instituteId) => ['platform', 'institutes', instituteId, 'branding'];

export function useInstituteBranding(instituteId) {
  return useQuery({
    queryKey: instituteBrandingKey(instituteId),
    queryFn: () => apiFetch(`/platform/institutes/${instituteId}/branding`),
    refetchInterval: (query) => (query.state.data?.kinds.some((entry) => entry.state === 'PENDING') ? POLL_WHILE_PENDING_MS : false),
  });
}

export function useUploadInstituteBranding(instituteId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ kind, file }) => {
      const body = new FormData();
      body.append('file', file);
      return apiFetch(`/platform/institutes/${instituteId}/branding/${kind}`, { method: 'PUT', body });
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey: instituteBrandingKey(instituteId) }),
  });
}

export function useRemoveInstituteBranding(instituteId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (kind) => apiFetch(`/platform/institutes/${instituteId}/branding/${kind}`, { method: 'DELETE' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: instituteBrandingKey(instituteId) }),
  });
}
