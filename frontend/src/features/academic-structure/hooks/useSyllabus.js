import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { SYLLABUS_OWNERS, syllabusApiPath, syllabusDraftRequest, syllabusQueryKey } from '@/features/academic-structure/lib/syllabus';

export function useSyllabusView(owner) {
  return useQuery({
    queryKey: syllabusQueryKey(owner),
    queryFn: () => apiFetch(syllabusApiPath(owner)),
    enabled: owner.id > 0,
  });
}

export function useSyllabusVersion(owner, versionNumber) {
  return useQuery({
    queryKey: [...syllabusQueryKey(owner), 'versions', versionNumber],
    queryFn: () => apiFetch(`${syllabusApiPath(owner)}/versions/${versionNumber}`),
    enabled: owner.id > 0 && versionNumber !== null,
  });
}

function useInvalidateSyllabus(owner) {
  const queryClient = useQueryClient();
  return () => {
    queryClient.invalidateQueries({ queryKey: syllabusQueryKey(owner) });
    queryClient.invalidateQueries({ queryKey: [SYLLABUS_OWNERS[owner.kind].queryKey] });
  };
}

export function useSaveSyllabusDraft(owner) {
  const invalidate = useInvalidateSyllabus(owner);
  return useMutation({
    mutationFn: (values) =>
      apiFetch(`${syllabusApiPath(owner)}/draft`, { method: 'PUT', body: JSON.stringify(syllabusDraftRequest(values)) }),
    onSuccess: invalidate,
  });
}

export function useCreateSyllabusDraftFromCurrent(owner) {
  const invalidate = useInvalidateSyllabus(owner);
  return useMutation({
    mutationFn: () => apiFetch(`${syllabusApiPath(owner)}/draft-from-current`, { method: 'POST' }),
    onSuccess: invalidate,
  });
}

export function usePublishSyllabusDraft(owner) {
  const invalidate = useInvalidateSyllabus(owner);
  return useMutation({
    mutationFn: () => apiFetch(`${syllabusApiPath(owner)}/publish`, { method: 'POST' }),
    onSuccess: invalidate,
  });
}

export function useAssociateSyllabus(owner) {
  const invalidate = useInvalidateSyllabus(owner);
  return useMutation({
    mutationFn: (sourceId) =>
      apiFetch(`${syllabusApiPath(owner)}/association`, { method: 'PUT', body: JSON.stringify({ sourceId }) }),
    onSuccess: invalidate,
  });
}

export function useDissociateSyllabus(owner) {
  const invalidate = useInvalidateSyllabus(owner);
  return useMutation({
    mutationFn: ({ copyCurrent }) =>
      apiFetch(`${syllabusApiPath(owner)}/association?copyCurrent=${copyCurrent}`, { method: 'DELETE' }),
    onSuccess: invalidate,
  });
}

export function useDiscardSyllabusDraft(owner) {
  const invalidate = useInvalidateSyllabus(owner);
  return useMutation({
    mutationFn: () => apiFetch(`${syllabusApiPath(owner)}/draft`, { method: 'DELETE' }),
    onSuccess: invalidate,
  });
}
