import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const PENDING_APPROVALS_COUNT_KEY = ['approvals', 'pending-count'];

export function usePendingApprovals() {
  return useQuery({
    queryKey: PENDING_APPROVALS_COUNT_KEY,
    queryFn: () => apiFetch('/approvals/pending-count'),
  });
}

export function usePendingApprovalsCount() {
  const { data } = usePendingApprovals();
  return data?.total ?? 0;
}
