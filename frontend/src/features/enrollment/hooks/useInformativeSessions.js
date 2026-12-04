import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const INFORMATIVE_SESSIONS_KEY = ['informative-sessions'];

const STALE_REGISTRATION_CODES = ['SESSION_FULL', 'ALREADY_REGISTERED_FOR_INFORMATIVE_SESSION'];

export function useInformativeSessions({ status = 'SCHEDULED', from } = {}) {
  const query = new URLSearchParams({ status, ...(from ? { from } : {}) });
  return useQuery({
    queryKey: [...INFORMATIVE_SESSIONS_KEY, { status, from: from ?? null }],
    queryFn: () => apiFetch(`/informative-sessions?${query}`),
  });
}

export function useRegisterForInformativeSession(sessionId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => apiFetch(`/informative-sessions/${sessionId}/register`, { method: 'POST' }),
    onSuccess: (updated) =>
      queryClient.setQueriesData({ queryKey: INFORMATIVE_SESSIONS_KEY }, (sessions) =>
        sessions?.map((session) => (session.id === updated.id ? updated : session)),
      ),
    onError: (error) => {
      if (STALE_REGISTRATION_CODES.includes(error?.code)) {
        queryClient.invalidateQueries({ queryKey: INFORMATIVE_SESSIONS_KEY });
      }
    },
  });
}
