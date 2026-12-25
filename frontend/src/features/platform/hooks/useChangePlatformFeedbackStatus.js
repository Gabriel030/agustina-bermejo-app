import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { feedbackDetailKey, useInvalidateFeedbackLists } from '@/features/platform/hooks/usePlatformFeedbackDetail';

export function useChangePlatformFeedbackStatus(feedbackId) {
  const queryClient = useQueryClient();
  const invalidateLists = useInvalidateFeedbackLists();
  return useMutation({
    mutationFn: (status) => apiFetch(`/platform/feedback/${feedbackId}/status`, { method: 'PUT', body: JSON.stringify({ status }) }),
    onSuccess: (changed) => {
      queryClient.setQueryData(feedbackDetailKey(feedbackId), (detail) => (detail ? { ...detail, status: changed.status, statusChangedAt: changed.statusChangedAt } : detail));
      return invalidateLists();
    },
  });
}
