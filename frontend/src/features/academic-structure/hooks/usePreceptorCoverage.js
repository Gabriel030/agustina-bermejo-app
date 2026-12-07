import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { COVERAGE_PAGE_SIZE } from '@/features/academic-structure/lib/preceptorCoverage';

export function usePreceptorCoverageTargets({ kind, status, search, page = 0, size = COVERAGE_PAGE_SIZE }) {
  const params = new URLSearchParams({ page: String(page), size: String(size) });
  if (kind && kind !== 'ALL') params.set('kind', kind);
  if (status && status !== 'ALL') params.set('status', status);
  if (search) params.set('search', search);
  return useQuery({
    queryKey: ['preceptor-coverage', 'uncovered', { kind, status, search, page, size }],
    queryFn: () => apiFetch(`/preceptor-coverage/uncovered?${params.toString()}`),
    placeholderData: keepPreviousData,
  });
}

export function useReassignPreceptorCoverage() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ preceptorId, targets }) =>
      apiFetch('/preceptor-coverage/reassign', {
        method: 'POST',
        body: JSON.stringify({ preceptorId, targets }),
      }),
    meta: { handlesOwnError: true },
    onSettled: () => {
      queryClient.invalidateQueries({ queryKey: ['preceptor-coverage'] });
    },
  });
}
