import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const BRANDING_PATH = '/institution/branding';
export const INSTITUTION_BRANDING_KEY = ['institution', 'branding'];

export function useInstitutionBranding() {
  return useQuery({
    queryKey: INSTITUTION_BRANDING_KEY,
    queryFn: () => apiFetch(BRANDING_PATH),
    staleTime: 10 * 60 * 1000,
    retry: false,
  });
}

export function useUploadBranding() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ kind, file }) => {
      const body = new FormData();
      body.append('file', file);
      return apiFetch(`${BRANDING_PATH}/${kind}`, { method: 'PUT', body });
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey: INSTITUTION_BRANDING_KEY }),
  });
}

export function useRemoveBranding() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (kind) => apiFetch(`${BRANDING_PATH}/${kind}`, { method: 'DELETE' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: INSTITUTION_BRANDING_KEY }),
  });
}
