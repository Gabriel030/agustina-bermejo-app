import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function usePreceptorReplacements() {
  return useQuery({
    queryKey: ['preceptor-coverages'],
    queryFn: () => apiFetch('/preceptor-coverages'),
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
