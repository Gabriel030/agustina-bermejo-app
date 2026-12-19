import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { INFORMATIVE_SESSIONS_KEY } from '@/features/enrollment';

export function useSaveInformativeSession(sessionId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload) =>
      apiFetch(sessionId == null ? '/informative-sessions' : `/informative-sessions/${sessionId}`, {
        method: sessionId == null ? 'POST' : 'PUT',
        body: JSON.stringify(payload),
      }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: INFORMATIVE_SESSIONS_KEY }),
  });
}

export function useCancelInformativeSession(sessionId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (reason) =>
      apiFetch(`/informative-sessions/${sessionId}/cancel`, {
        method: 'POST',
        ...(reason ? { body: JSON.stringify({ reason }) } : {}),
      }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: INFORMATIVE_SESSIONS_KEY }),
  });
}
