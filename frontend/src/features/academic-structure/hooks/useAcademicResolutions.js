import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { planUpdateRequest } from '@/features/academic-structure/lib/resolutionPlan';

export function useAcademicResolutions() {
  return useQuery({
    queryKey: ['academic-resolutions'],
    queryFn: () => apiFetch('/academic-resolutions'),
  });
}

export function useCurriculumPlanDetail(planId) {
  return useQuery({
    queryKey: ['curriculum-plan-detail', planId],
    queryFn: () => apiFetch(`/curriculum-plans/${planId}`),
    enabled: !!planId,
  });
}

export function useCurriculumPlanPrecheck(planId) {
  return useQuery({
    queryKey: ['curriculum-plan-precheck', planId],
    queryFn: () => apiFetch(`/curriculum-plans/${planId}/precheck`),
    enabled: !!planId,
  });
}

export function useSaveAcademicResolution() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ resolutionId, body }) =>
      apiFetch(resolutionId ? `/academic-resolutions/${resolutionId}` : '/academic-resolutions', {
        method: resolutionId ? 'PUT' : 'POST',
        body: JSON.stringify(body),
      }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['academic-resolutions'] }),
  });
}

export function useLinkCurriculumPlanResolution(planId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ plan, resolutionId }) =>
      apiFetch(`/curriculum-plans/${planId}`, {
        method: 'PUT',
        body: JSON.stringify(planUpdateRequest(plan, resolutionId)),
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['curriculum-plan-detail', planId] });
      queryClient.invalidateQueries({ queryKey: ['curriculum-plan-precheck', planId] });
      queryClient.invalidateQueries({ queryKey: ['curriculum-plans'] });
    },
  });
}
