import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useReportSignatories(type) {
  return useQuery({
    queryKey: ['reports', 'signatories', type],
    queryFn: () => apiFetch(`/reports/${type}/signatories`),
  });
}

export function useReplaceReportSignatories(type) {
  const queryClient = useQueryClient();
  return useMutation({
    meta: { handlesOwnError: true },
    mutationFn: ({ firstSignatoryId, secondSignatoryId }) =>
      apiFetch(`/reports/${type}/signatories`, {
        method: 'PUT',
        body: JSON.stringify({ firstSignatoryId, secondSignatoryId }),
      }),
    onSuccess: (data) => queryClient.setQueryData(['reports', 'signatories', type], data),
  });
}
