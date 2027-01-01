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

export function useSendAnnouncementNow(sectionId, type) {
  const queryClient = useQueryClient();
  const base = rutaDeSeccion(type);
  return useMutation({
    mutationFn: (announcementId) => apiFetch(`/announcements/${announcementId}/publish`, { method: 'POST' }),
    onSettled: (_data, _error, announcementId) => {
      queryClient.invalidateQueries({ queryKey: [base, sectionId, 'announcements'] });
      queryClient.invalidateQueries({ queryKey: ['announcements', announcementId, 'recipients'] });
    },
  });
}
