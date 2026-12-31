import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { sessionRegistrantsKey } from '@/features/informative-sessions/hooks/useSessionRegistrants';

function useRegistrantMutation(sessionId, mutationFn) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSettled: () => queryClient.invalidateQueries({ queryKey: sessionRegistrantsKey(sessionId) }),
  });
}

export function useSetRegistrantAttendance(sessionId) {
  return useRegistrantMutation(sessionId, ({ registrantId, attended }) =>
    apiFetch(`/informative-sessions/${sessionId}/registrants/${registrantId}/attendance`, {
      method: 'PUT',
      body: JSON.stringify({ attended }),
    }));
}

export function usePassRegistrantToProspect(sessionId) {
  return useRegistrantMutation(sessionId, (registrantId) =>
    apiFetch(`/informative-sessions/${sessionId}/registrants/${registrantId}/prospect`, { method: 'POST' }));
}
