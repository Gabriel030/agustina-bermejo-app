import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useSectionInstructorAssignments(sectionIds) {
  return useQueries({
    queries: sectionIds.map((sectionId) => ({
      queryKey: ['course-section-instructors', sectionId],
      queryFn: () => apiFetch(`/course-sections/${sectionId}/instructors`),
    })),
  });
}

async function applyStep(step) {
  if (step.kind === 'settings') {
    return apiFetch(`/academic-offering-cycles/${step.cycleId}/course-settings`, { method: 'PUT', body: JSON.stringify(step.body) });
  }
  if (step.kind === 'schedule') {
    return apiFetch(`/course-sections/${step.sectionId}/schedule`, { method: 'PUT', body: JSON.stringify({ slots: step.slots }) });
  }
  if (step.kind === 'preceptors') {
    return apiFetch(`/preceptor-assignments/course-sections/${step.sectionId}`, { method: 'PUT', body: JSON.stringify({ personIds: step.personIds }) });
  }
  await apiFetch(`/course-sections/${step.sectionId}/instructors`, {
    method: 'POST',
    body: JSON.stringify({ instructorId: step.instructorId, role: 'LEAD' }),
  });
  for (const assignmentId of step.replacedAssignmentIds) {
    await apiFetch(`/course-sections/${step.sectionId}/instructors/${assignmentId}`, { method: 'DELETE' });
  }
  return null;
}

export function useApplyEditionChanges() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (steps) => {
      for (const step of steps) await applyStep(step);
    },
    onSettled: () => Promise.all(
      ['ciclos', 'ciclo', 'ciclo-secciones', 'ciclo-ocupacion', 'course-section-instructors']
        .map((key) => queryClient.invalidateQueries({ queryKey: [key] })),
    ),
  });
}

export function useCloseCourseRegistration() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ cycleId, reason }) =>
      apiFetch(`/academic-offering-cycles/${cycleId}/close-registration`, { method: 'POST', body: JSON.stringify({ reason }) }),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['ciclos'] }),
  });
}

export function useCourseSuspensionPreview(cycleId, enabled) {
  return useQuery({
    queryKey: ['course-suspension-preview', cycleId],
    queryFn: () => apiFetch(`/academic-offering-cycles/${cycleId}/suspension-preview`),
    enabled,
    gcTime: 0,
  });
}

export function useSuspendCourse() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ cycleId, reason }) =>
      apiFetch(`/academic-offering-cycles/${cycleId}/suspend`, { method: 'POST', body: JSON.stringify({ reason }) }),
    onSettled: () => Promise.all(
      ['ciclos', 'ciclo', 'ciclo-secciones', 'ciclo-ocupacion', 'course-suspension-preview']
        .map((key) => queryClient.invalidateQueries({ queryKey: [key] })),
    ),
  });
}
