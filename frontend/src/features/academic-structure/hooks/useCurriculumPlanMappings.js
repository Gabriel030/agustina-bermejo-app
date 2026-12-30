import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { toReplaceItemsRequest } from '@/features/academic-structure/lib/resolutionPlan';

export function useCurriculumPlanMappings(planId) {
  return useQuery({
    queryKey: ['curriculum-plan-mappings', planId],
    queryFn: () => apiFetch(`/curriculum-plans/${planId}/mappings`),
    enabled: !!planId,
  });
}

export function useCurriculumPlanMapping(mappingId) {
  return useQuery({
    queryKey: ['curriculum-plan-mapping', mappingId],
    queryFn: () => apiFetch(`/curriculum-plan-mappings/${mappingId}`),
    enabled: !!mappingId,
  });
}

function useInvalidateMappingData(planId, mappingId) {
  const queryClient = useQueryClient();
  return () => {
    queryClient.invalidateQueries({ queryKey: ['curriculum-plan-mappings', planId] });
    queryClient.invalidateQueries({ queryKey: ['curriculum-plan-mapping', mappingId] });
    queryClient.invalidateQueries({ queryKey: ['curriculum-plan-precheck', planId] });
  };
}

export function useCreateCurriculumPlanMapping(planId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (fromPlanId) =>
      apiFetch(`/curriculum-plans/${planId}/mappings`, { method: 'POST', body: JSON.stringify({ fromPlanId }) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['curriculum-plan-mappings', planId] }),
  });
}

export function useReplaceCurriculumPlanMappingItems(planId, mappingId) {
  const invalidate = useInvalidateMappingData(planId, mappingId);
  return useMutation({
    mutationFn: (items) =>
      apiFetch(`/curriculum-plan-mappings/${mappingId}/items`, {
        method: 'PUT',
        body: JSON.stringify(toReplaceItemsRequest(items)),
      }),
    onSuccess: invalidate,
  });
}

export function useRefreshCurriculumPlanMappingProposals(planId, mappingId) {
  const invalidate = useInvalidateMappingData(planId, mappingId);
  return useMutation({
    mutationFn: () => apiFetch(`/curriculum-plan-mappings/${mappingId}/refresh-proposals`, { method: 'POST' }),
    onSuccess: invalidate,
  });
}

export function useSubmitCurriculumPlanMapping(planId, mappingId) {
  const invalidate = useInvalidateMappingData(planId, mappingId);
  return useMutation({
    mutationFn: () => apiFetch(`/curriculum-plan-mappings/${mappingId}/submit`, { method: 'POST' }),
    onSuccess: invalidate,
  });
}

export function useReturnCurriculumPlanMapping(planId, mappingId) {
  const invalidate = useInvalidateMappingData(planId, mappingId);
  return useMutation({
    mutationFn: (notes) =>
      apiFetch(`/curriculum-plan-mappings/${mappingId}/return`, { method: 'POST', body: JSON.stringify({ notes }) }),
    onSuccess: invalidate,
  });
}

export function usePublishCurriculumPlanMapping(planId, mappingId) {
  const invalidate = useInvalidateMappingData(planId, mappingId);
  return useMutation({
    mutationFn: () => apiFetch(`/curriculum-plan-mappings/${mappingId}/publish`, { method: 'POST' }),
    onSuccess: invalidate,
  });
}
