import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function usePreceptorReplacements() {
  return useQuery({
    queryKey: ['preceptor-coverages'],
    queryFn: () => apiFetch('/preceptor-coverages'),
  });
}

export function usePreceptorHolderAssignments(holderPersonId) {
  return useQuery({
    queryKey: ['preceptor-coverages', 'holder-assignments', holderPersonId],
    queryFn: () => apiFetch(`/preceptor-coverages/holder-assignments?holderPersonId=${holderPersonId}`),
    enabled: Boolean(holderPersonId),
  });
}

export function useCreatePreceptorReplacement() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (request) =>
      apiFetch('/preceptor-coverages', {
        method: 'POST',
        body: JSON.stringify(request),
      }),
    meta: { handlesOwnError: true },
    onSettled: () => {
      queryClient.invalidateQueries({ queryKey: ['preceptor-coverages'] });
    },
  });
}

function usePreceptorReplacementAction(actionPath) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (coverageId) => apiFetch(`/preceptor-coverages/${coverageId}/${actionPath}`, { method: 'POST' }),
    meta: { handlesOwnError: true },
    onSettled: () => {
      queryClient.invalidateQueries({ queryKey: ['preceptor-coverages'] });
    },
  });
}

export function useEndPreceptorReplacement() {
  return usePreceptorReplacementAction('end');
}

export function useCancelPreceptorReplacement() {
  return usePreceptorReplacementAction('cancel');
}
