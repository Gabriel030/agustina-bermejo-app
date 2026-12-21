import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { sessionRegistrantsKey } from '@/features/informative-sessions/hooks/useSessionRegistrants';

export function useResendRegistrantEmailVerification(sessionId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (registrantId) =>
      apiFetch(`/informative-sessions/${sessionId}/registrants/${registrantId}/email-verification/resend`, { method: 'POST' }),
    onSettled: () => queryClient.invalidateQueries({ queryKey: sessionRegistrantsKey(sessionId) }),
  });
}
