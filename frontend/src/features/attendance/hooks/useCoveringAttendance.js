import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

function coveringPath(type, sectionId) {
  return `/${type === 'COURSE' ? 'course-sections' : 'program-sections'}/${sectionId}/covering-attendance`;
}

const coveringKey = (type, sectionId, classDate) => ['attendance', 'covering', type, sectionId, classDate];

export function useCoveringAttendance(type, sectionId, classDate) {
  return useQuery({
    queryKey: coveringKey(type, sectionId, classDate),
    queryFn: () => apiFetch(`${coveringPath(type, sectionId)}?classDate=${classDate}`),
    enabled: !!type && !!sectionId && !!classDate,
  });
}

export function useRecordCoveringTeacher(type, sectionId, classDate) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ instructorId, body }) =>
      apiFetch(`${coveringPath(type, sectionId)}/teachers/${instructorId}?classDate=${classDate}`, {
        method: 'PUT',
        body: JSON.stringify(body),
      }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: coveringKey(type, sectionId, classDate) }),
  });
}

export function useSaveCoveringAttendance(type, sectionId, classDate) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (entries) =>
      apiFetch(coveringPath(type, sectionId), { method: 'POST', body: JSON.stringify({ classDate, entries }) }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: coveringKey(type, sectionId, classDate) });
      queryClient.invalidateQueries({ queryKey: ['attendance', 'absence-report', type, sectionId] });
    },
  });
}
