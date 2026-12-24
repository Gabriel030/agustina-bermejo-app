import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useDebtBlockExceptionRequest(context, termId) {
  return useQuery({
    queryKey: ['me', 'debt-block-exception-requests', context, termId],
    queryFn: () => apiFetch(`/me/debt-block-exception-requests?context=${context}&termId=${termId}`),
    enabled: termId != null,
  });
}
