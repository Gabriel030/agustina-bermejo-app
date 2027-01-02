import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { rutaDeSeccion } from './useAvisos';

export function usePublishPreview(announcementId) {
  return useQuery({
    queryKey: ['announcements', announcementId, 'publish-preview'],
    queryFn: () => apiFetch(`/announcements/${announcementId}/publish-preview`),
    enabled: !!announcementId,
    staleTime: 0,
  });
}

function useAnnouncementTransition(sectionId, type, request) {
  const queryClient = useQueryClient();
  const base = rutaDeSeccion(type);
  return useMutation({
    mutationFn: request,
    onSettled: (_data, _error, variables) => {
      const announcementId = variables?.announcementId ?? variables;
      queryClient.invalidateQueries({ queryKey: [base, sectionId, 'announcements'] });
      queryClient.invalidateQueries({ queryKey: ['announcements', announcementId, 'recipients'] });
    },
  });
}

export function useSendAnnouncementNow(sectionId, type) {
  return useAnnouncementTransition(sectionId, type, (announcementId) =>
    apiFetch(`/announcements/${announcementId}/publish`, { method: 'POST' }),
  );
}

export function useScheduleDraft(sectionId, type) {
  return useAnnouncementTransition(sectionId, type, ({ announcementId, scheduledFor }) =>
    apiFetch(`/announcements/${announcementId}/publish`, { method: 'POST', body: JSON.stringify({ scheduledFor }) }),
  );
}

export function useUnscheduleAnnouncement(sectionId, type) {
  return useAnnouncementTransition(sectionId, type, (announcementId) =>
    apiFetch(`/announcements/${announcementId}/unschedule`, { method: 'POST' }),
  );
}
