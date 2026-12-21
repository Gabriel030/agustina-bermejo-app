import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const TEACHER_ATTENDANCE_STALE_TIME_MS = 30_000;

export const teacherAttendanceKey = (classSessionId) => ['attendance', 'teacher-attendance', classSessionId];

function sectionPath(type) {
  return type === 'COURSE' ? 'course-sections' : 'program-sections';
}

export function useClassSessionTeacherAttendance(classSessionId, { enabled = true } = {}) {
  return useQuery({
    queryKey: teacherAttendanceKey(classSessionId),
    queryFn: () => apiFetch(`/class-sessions/${classSessionId}/teacher-attendance`),
    enabled: enabled && classSessionId != null,
    staleTime: TEACHER_ATTENDANCE_STALE_TIME_MS,
  });
}

export function useSectionInstructors(type, sectionId, { enabled = true } = {}) {
  return useQuery({
    queryKey: ['attendance', 'section-instructors', type, sectionId],
    queryFn: () => apiFetch(`/${sectionPath(type)}/${sectionId}/instructors`),
    enabled: enabled && !!sectionId,
  });
}

export function useRecordTeacherAttendance(classSessionId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ instructorId, body }) =>
      apiFetch(`/class-sessions/${classSessionId}/teacher-attendance/${instructorId}`, {
        method: 'PUT',
        body: JSON.stringify(body),
      }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: teacherAttendanceKey(classSessionId) }),
  });
}
