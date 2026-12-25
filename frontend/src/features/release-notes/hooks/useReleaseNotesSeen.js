import { useCallback } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const seenKey = (role) => ['release-notes', 'seen', role];

export function useReleaseNotesSeen(role) {
  const queryClient = useQueryClient();
  const query = useQuery({
    queryKey: seenKey(role),
    queryFn: () => apiFetch(`/me/release-notes/seen?role=${encodeURIComponent(role)}`),
    enabled: Boolean(role),
    staleTime: Infinity,
    retry: 1,
  });
  const mutation = useMutation({
    mutationFn: (release) => apiFetch('/me/release-notes/seen', { method: 'PUT', body: JSON.stringify({ role, release }) }),
    meta: { handlesOwnError: true },
    retry: 1,
    retryDelay: 300,
    onSuccess: (_data, release) => {
      queryClient.setQueryData(seenKey(role), (current) => ({
        lastSeenRelease: Math.max(current?.lastSeenRelease ?? 0, release),
      }));
    },
  });
  const { mutateAsync } = mutation;
  const markSeen = useCallback(
    async (release) => {
      try {
        await mutateAsync(release);
      } catch {
        return;
      }
    },
    [mutateAsync],
  );

  return {
    lastSeenRelease: query.data?.lastSeenRelease ?? null,
    isLoaded: query.isSuccess,
    isError: query.isError,
    markSeen,
  };
}
