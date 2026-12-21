import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

function attendanceRegimeKey(programId) {
  return ['programs', String(programId), 'attendance-regime'];
}

export function useProgramAttendanceRegime(programId) {
  return useQuery({
    queryKey: attendanceRegimeKey(programId),
    queryFn: () => apiFetch(`/programs/${programId}/attendance-regime`),
    enabled: Boolean(programId),
  });
}

export function useSaveProgramAttendanceRegime(programId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload) =>
      apiFetch(`/programs/${programId}/attendance-regime`, { method: 'PUT', body: JSON.stringify(payload) }),
    onSuccess: (saved) => queryClient.setQueryData(attendanceRegimeKey(programId), saved),
  });
}
