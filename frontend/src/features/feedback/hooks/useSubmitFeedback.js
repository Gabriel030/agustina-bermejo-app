import { useMutation } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useSubmitFeedback() {
  return useMutation({
    mutationFn: (feedbackForm) => apiFetch('/feedback', { method: 'POST', body: feedbackForm }),
  });
}
