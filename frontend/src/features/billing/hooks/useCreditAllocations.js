import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useStudentCreditAllocations(studentId) {
  return useQuery({
    queryKey: ['students', studentId, 'credit-allocations'],
    queryFn: () => apiFetch(`/students/${studentId}/current-account/allocations`),
    enabled: !!studentId,
    select: (response) => response.allocations,
  });
}

export function useUndoCreditAllocation(studentId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ allocationId, reason }) =>
      apiFetch(`/students/${studentId}/current-account/allocations/${allocationId}/undo`, {
        method: 'POST',
        body: JSON.stringify({ reason }),
      }),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['students'] }),
  });
}
