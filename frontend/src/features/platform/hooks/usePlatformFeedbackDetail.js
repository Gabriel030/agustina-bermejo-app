import { useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { FEEDBACK_LIST_KEY, FEEDBACK_NEW_COUNT_KEY } from '@/features/platform/hooks/usePlatformFeedback';

export const feedbackDetailKey = (feedbackId) => ['platform-feedback-detail', feedbackId];

export function useInvalidateFeedbackLists() {
  const queryClient = useQueryClient();
  return () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: FEEDBACK_LIST_KEY }),
      queryClient.invalidateQueries({ queryKey: FEEDBACK_NEW_COUNT_KEY }),
    ]);
}

export function usePlatformFeedbackDetail(feedbackId) {
  const invalidateLists = useInvalidateFeedbackLists();
  return useQuery({
    queryKey: feedbackDetailKey(feedbackId),
    enabled: Boolean(feedbackId),
    queryFn: async () => {
      const detail = await apiFetch(`/platform/feedback/${feedbackId}`);
      invalidateLists();
      return detail;
    },
    staleTime: 0,
    gcTime: 0,
  });
}
