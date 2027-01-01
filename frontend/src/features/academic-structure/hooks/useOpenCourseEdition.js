import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const post = (path, body) => apiFetch(path, { method: 'POST', ...(body && { body: JSON.stringify(body) }) });

async function openCourseEdition({ cycleBody, sections, preceptorIds }, onCycleCreated) {
  const cycle = await post('/academic-offering-cycles', cycleBody);
  onCycleCreated(cycle.id);
  for (const { instructorId, body } of sections) {
    const sectionId = await post(`/academic-offering-cycles/${cycle.id}/sections`, body);
    await post(`/course-sections/${sectionId}/instructors`, { instructorId, role: 'LEAD' });
    if (preceptorIds.length) {
      await apiFetch(`/preceptor-assignments/course-sections/${sectionId}`, { method: 'PUT', body: JSON.stringify({ personIds: preceptorIds }) });
    }
  }
  await post(`/academic-offering-cycles/${cycle.id}/submit`);
  return cycle;
}

export function useOpenCourseEdition(onCycleCreated) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (request) => openCourseEdition(request, onCycleCreated),
    onSettled: () => Promise.all(
      ['ciclos', 'ciclo', 'ciclo-secciones'].map((key) => queryClient.invalidateQueries({ queryKey: [key] })),
    ),
  });
}
