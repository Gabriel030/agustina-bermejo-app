import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function usePlanCorrectionHistory(planId, enabled = true) {
  return useQuery({
    queryKey: ['plan-corrections', planId],
    queryFn: () => apiFetch(`/curriculum-plans/${planId}/corrections`),
    enabled: Boolean(planId) && enabled,
  });
}

export function usePlanCorrectionPreview(planId) {
  return useMutation({
    mutationFn: (body) => apiFetch(`/curriculum-plans/${planId}/corrections/preview`, { method: 'POST', body: JSON.stringify(body) }),
  });
}

export function useConfirmPlanCorrection(planId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body) => apiFetch(`/curriculum-plans/${planId}/corrections`, { method: 'POST', body: JSON.stringify(body) }),
    onSuccess: () => {
      ['plan-corrections', 'curriculum-plans', 'curriculum-plan-subjects', 'program-subjects', 'prerequisites', 'corequisites', 'plan-mappings'].forEach(
        (key) => queryClient.invalidateQueries({ queryKey: [key] }),
      );
    },
  });
}
