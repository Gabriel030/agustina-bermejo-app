import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const RESOLVED_PAGE_SIZE = 100;

const RESOLVED_KEY = ['attendance', 'change-requests', 'resolved'];

export function useResolvedAttendanceRequests({ result, size = RESOLVED_PAGE_SIZE }) {
  return useQuery({
    queryKey: [...RESOLVED_KEY, result ?? 'ALL', size],
    queryFn: () => {
      const params = new URLSearchParams({ page: '0', size: String(size) });
      if (result) params.set('result', result);
      return apiFetch(`/attendance/change-requests/resolved?${params}`);
    },
    placeholderData: keepPreviousData,
  });
}

export function useResolvedJustifications({ status, size = RESOLVED_PAGE_SIZE }) {
  return useQuery({
    queryKey: ['attendance', 'justifications', status, size],
    queryFn: () => apiFetch(`/attendance/justifications?status=${status}&page=0&size=${size}`),
    placeholderData: keepPreviousData,
  });
}

export function useRevertJustificationDecision() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ attendanceId, reason }) =>
      apiFetch(`/attendance/${attendanceId}/revert-justification-decision`, {
        method: 'POST',
        body: JSON.stringify({ reason }),
      }),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['attendance', 'justifications'] }),
  });
}

export function useRevertAttendanceDecision() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, reason }) =>
      apiFetch(`/attendance/change-requests/${id}/revert`, { method: 'POST', body: JSON.stringify({ reason }) }),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['attendance', 'change-requests'] }),
  });
}
