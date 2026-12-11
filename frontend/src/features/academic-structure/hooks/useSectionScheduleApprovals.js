import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { DEFAULT_SECTION_KIND, sectionModificationPath } from '@/features/academic-structure/lib/sectionScheduleApprovals';

export const PENDING_SECTION_SCHEDULE_REQUESTS_KEY = ['section-modification-requests', 'pending'];

export function usePendingSectionScheduleRequests() {
  return useQuery({
    queryKey: PENDING_SECTION_SCHEDULE_REQUESTS_KEY,
    queryFn: () => apiFetch('/section-modification-requests/pending'),
  });
}

export function useSectionScheduleChangePreview(sectionId, slots, enabled, sectionKind = DEFAULT_SECTION_KIND) {
  return useQuery({
    queryKey: ['section-modification-preview', sectionKind, sectionId, slots],
    queryFn: () =>
      apiFetch(`${sectionModificationPath(sectionKind, sectionId)}/preview`, {
        method: 'POST',
        body: JSON.stringify({ slots }),
      }),
    enabled,
    retry: false,
  });
}

function useSectionScheduleDecisionInvalidation() {
  const queryClient = useQueryClient();
  return () => {
    queryClient.invalidateQueries({ queryKey: ['section-modification-requests'] });
    queryClient.invalidateQueries({ queryKey: ['ciclo-secciones'] });
    queryClient.invalidateQueries({ queryKey: ['ciclos'] });
    queryClient.invalidateQueries({ queryKey: ['ciclo'] });
  };
}

export function useApproveSectionScheduleChange() {
  const invalidate = useSectionScheduleDecisionInvalidation();
  return useMutation({
    mutationFn: ({ sectionKind = DEFAULT_SECTION_KIND, sectionId }) =>
      apiFetch(`${sectionModificationPath(sectionKind, sectionId)}/approve`, { method: 'POST' }),
    onSettled: invalidate,
  });
}

export function useRejectSectionScheduleChange() {
  const invalidate = useSectionScheduleDecisionInvalidation();
  return useMutation({
    mutationFn: ({ sectionKind = DEFAULT_SECTION_KIND, sectionId, reason }) =>
      apiFetch(`${sectionModificationPath(sectionKind, sectionId)}/reject`, {
        method: 'POST',
        body: JSON.stringify({ reason }),
      }),
    onSettled: invalidate,
  });
}
