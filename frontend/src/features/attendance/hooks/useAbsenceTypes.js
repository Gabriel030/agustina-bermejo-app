import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const ABSENCE_TYPES_PATH = '/attendance/absence-types';
export const ABSENCE_TYPES_KEY = ['attendance', 'absence-types'];

export function useAbsenceTypes({ enabled = true } = {}) {
  return useQuery({
    queryKey: ABSENCE_TYPES_KEY,
    queryFn: () => apiFetch(ABSENCE_TYPES_PATH),
    enabled,
    retry: false,
  });
}

function useAbsenceTypeMutation(mutationFn) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ABSENCE_TYPES_KEY }),
  });
}

export function useCreateAbsenceType() {
  return useAbsenceTypeMutation((body) => apiFetch(ABSENCE_TYPES_PATH, { method: 'POST', body: JSON.stringify(body) }));
}

export function useUpdateAbsenceType() {
  return useAbsenceTypeMutation(({ id, ...body }) => apiFetch(`${ABSENCE_TYPES_PATH}/${id}`, { method: 'PUT', body: JSON.stringify(body) }));
}

export function useSetAbsenceTypeActive() {
  return useAbsenceTypeMutation(({ id, active }) =>
    apiFetch(`${ABSENCE_TYPES_PATH}/${id}/active`, { method: 'PUT', body: JSON.stringify({ active }) }),
  );
}

export function useAssignAbsenceType(sectionEnrollmentId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ attendanceId, absenceTypeId }) =>
      apiFetch(`/attendance/${attendanceId}/absence-type`, { method: 'PUT', body: JSON.stringify({ absenceTypeId }) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['section-enrollments', sectionEnrollmentId, 'attendance'] }),
  });
}
