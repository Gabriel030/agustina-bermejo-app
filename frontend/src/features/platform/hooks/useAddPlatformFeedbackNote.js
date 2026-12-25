import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { feedbackDetailKey } from '@/features/platform/hooks/usePlatformFeedbackDetail';

export function useAddPlatformFeedbackNote(feedbackId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body) => apiFetch(`/platform/feedback/${feedbackId}/notes`, { method: 'POST', body: JSON.stringify({ body }) }),
    onSuccess: (note) =>
      queryClient.setQueryData(feedbackDetailKey(feedbackId), (detail) => (detail ? { ...detail, notes: [...detail.notes, note] } : detail)),
  });
}
