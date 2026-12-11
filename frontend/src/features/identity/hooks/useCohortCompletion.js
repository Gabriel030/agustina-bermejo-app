import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useCohortSuggestion(programEnrollmentId, enabled) {
  return useQuery({
    queryKey: ['program-enrollment', programEnrollmentId, 'cohort-suggestion'],
    queryFn: () => apiFetch(`/program-enrollments/${programEnrollmentId}/cohort-suggestion`),
    enabled: !!programEnrollmentId && enabled,
    retry: false,
    gcTime: 0,
  });
}

export function useCompleteCohort(studentId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (programEnrollmentId) => apiFetch(`/program-enrollments/${programEnrollmentId}/cohort`, { method: 'POST' }),
    onSettled: () => {
      queryClient.invalidateQueries({ queryKey: ['alumno', studentId] });
      queryClient.invalidateQueries({ queryKey: ['program-enrollment'] });
    },
  });
}
