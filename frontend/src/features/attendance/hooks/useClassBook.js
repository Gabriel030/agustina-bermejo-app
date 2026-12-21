import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch, apiFetchBlob } from '@/api/client';

const PAGE_SIZE = 200;

function basePath(type) {
  return type === 'COURSE' ? 'course-sections' : 'program-sections';
}

export const classBookKey = (type, sectionId) => ['attendance', 'class-book', type, sectionId];

export function useClassBook(type, sectionId) {
  return useQuery({
    queryKey: classBookKey(type, sectionId),
    queryFn: () => apiFetch(`/${basePath(type)}/${sectionId}/class-book?size=${PAGE_SIZE}`),
    enabled: !!sectionId,
  });
}

export const classSessionRevisionsKey = (type, sectionId, classDate) => ['attendance', 'class-session-revisions', type, sectionId, classDate];

export function useClassSessionRevisions(type, sectionId, classDate) {
  return useQuery({
    queryKey: classSessionRevisionsKey(type, sectionId, classDate),
    queryFn: () => apiFetch(`/${basePath(type)}/${sectionId}/class-sessions/${classDate}/revisions`),
    enabled: !!sectionId && !!classDate,
  });
}

function notesRequest({ topic, observations, reason }) {
  if (reason === undefined) return { topic, observations };
  return { topic, observations, reason };
}

export function useUpdateClassSessionNotes(type, sectionId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (notes) =>
      apiFetch(`/${basePath(type)}/${sectionId}/class-sessions/${notes.classDate}`, {
        method: 'PATCH',
        body: JSON.stringify(notesRequest(notes)),
      }),
    onSuccess: (_response, notes) =>
      Promise.all([
        queryClient.invalidateQueries({ queryKey: classBookKey(type, sectionId) }),
        queryClient.invalidateQueries({ queryKey: classSessionRevisionsKey(type, sectionId, notes.classDate) }),
      ]),
  });
}

export async function downloadClassBook(type, sectionId, format) {
  const { blob, filename } = await apiFetchBlob(`/${basePath(type)}/${sectionId}/class-book/export?format=${format}`);
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  link.click();
  URL.revokeObjectURL(url);
  return filename;
}
