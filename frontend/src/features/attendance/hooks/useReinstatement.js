import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const SETTINGS_PATH = '/attendance/reinstatement-settings';
export const REINSTATEMENT_SETTINGS_KEY = ['attendance', 'reinstatement-settings'];

export function useReinstatementSettings({ enabled = true } = {}) {
  return useQuery({
    queryKey: REINSTATEMENT_SETTINGS_KEY,
    queryFn: () => apiFetch(SETTINGS_PATH),
    enabled,
    retry: false,
  });
}

export function useSaveReinstatementSettings() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body) => apiFetch(SETTINGS_PATH, { method: 'PUT', body: JSON.stringify(body) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: REINSTATEMENT_SETTINGS_KEY }),
  });
}

export function useReinstateEnrollment(sectionId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ enrollmentId, reason }) =>
      apiFetch(`/program-section-enrollments/${enrollmentId}/reinstatement`, { method: 'POST', body: JSON.stringify({ reason }) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['attendance', 'absence-report', 'PROGRAM', sectionId] }),
  });
}

export function useReinstatement(enrollmentId, { enabled = true } = {}) {
  return useQuery({
    queryKey: ['program-section-enrollments', enrollmentId, 'reinstatement'],
    queryFn: () => apiFetch(`/program-section-enrollments/${enrollmentId}/reinstatement`),
    enabled: enabled && !!enrollmentId,
    retry: false,
  });
}
