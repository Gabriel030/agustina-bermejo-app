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

export function useUpdateClassSessionNotes(type, sectionId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ classDate, topic, observations }) =>
      apiFetch(`/${basePath(type)}/${sectionId}/class-sessions/${classDate}`, {
        method: 'PATCH',
        body: JSON.stringify({ topic, observations }),
      }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: classBookKey(type, sectionId) }),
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
