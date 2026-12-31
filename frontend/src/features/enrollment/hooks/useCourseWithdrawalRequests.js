import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const ROOT = 'course-withdrawal-requests';
export const WITHDRAWAL_HISTORY_PAGE_SIZE = 10;

export function useOwnCourseWithdrawalRequests(courseEnrollmentId, enabled = true) {
  return useQuery({
    queryKey: [ROOT, 'own', String(courseEnrollmentId)],
    queryFn: () => apiFetch(`/me/course-enrollments/${courseEnrollmentId}/withdrawal-requests`),
    enabled: !!courseEnrollmentId && enabled,
  });
}

export function usePendingCourseWithdrawalRequests(courseId, enabled = true) {
  return useQuery({
    queryKey: [ROOT, 'pending', courseId ?? null],
    queryFn: () => apiFetch(`/course-withdrawal-requests${courseId ? `?courseId=${courseId}` : ''}`),
    enabled,
  });
}

export function useCourseWithdrawalHistory(page) {
  return useQuery({
    queryKey: [ROOT, 'history', page],
    queryFn: () => apiFetch(`/course-withdrawal-requests/history?page=${page}&size=${WITHDRAWAL_HISTORY_PAGE_SIZE}`),
    placeholderData: keepPreviousData,
  });
}

function useWithdrawalMutation(mutationFn, extraKeys = []) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSettled: () => {
      [[ROOT], ...extraKeys].forEach((queryKey) => queryClient.invalidateQueries({ queryKey }));
    },
  });
}

export function useRequestCourseWithdrawal(courseEnrollmentId) {
  return useWithdrawalMutation((reason) =>
    apiFetch(`/me/course-enrollments/${courseEnrollmentId}/withdrawal-requests`, {
      method: 'POST',
      body: JSON.stringify(reason ? { reason } : {}),
    }),
  );
}

export function useCancelCourseWithdrawalRequest() {
  return useWithdrawalMutation((requestId) => apiFetch(`/me/course-withdrawal-requests/${requestId}/cancel`, { method: 'POST' }));
}

export function useConfirmCourseWithdrawalRequest() {
  return useWithdrawalMutation(
    ({ requestId, reason, effectiveDate }) =>
      apiFetch(`/course-withdrawal-requests/${requestId}/confirm`, {
        method: 'POST',
        body: JSON.stringify(effectiveDate ? { reason, effectiveDate } : { reason }),
      }),
    [['course-enrollment'], ['alumno']],
  );
}

export function useRejectCourseWithdrawalRequest() {
  return useWithdrawalMutation(({ requestId, reason }) =>
    apiFetch(`/course-withdrawal-requests/${requestId}/reject`, { method: 'POST', body: JSON.stringify({ reason }) }),
  );
}
