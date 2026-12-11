import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { DEFAULT_SECTION_KIND, sectionModificationPath } from '@/features/academic-structure/lib/sectionScheduleApprovals';

export function useRequestSectionModification(cycleId, sectionKind = DEFAULT_SECTION_KIND) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ sectionId, slots }) =>
      apiFetch(sectionModificationPath(sectionKind, sectionId), {
        method: 'POST',
        body: JSON.stringify({ slots }),
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['ciclo-secciones', cycleId] });
      queryClient.invalidateQueries({ queryKey: ['ciclos'] });
    },
  });
}
