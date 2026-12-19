import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const keyOf = (studentId) => ['students', studentId, 'mirror-external-payer'];

export function useMirrorExternalPayer(studentId, { enabled = true } = {}) {
  return useQuery({
    queryKey: [...keyOf(studentId), 'overview'],
    queryFn: () => apiFetch(`/students/${studentId}/mirror-external-payer`),
    enabled: enabled && !!studentId,
  });
}

export function useMirrorExternalPayerStatus(studentId, { enabled = true } = {}) {
  return useQuery({
    queryKey: [...keyOf(studentId), 'status'],
    queryFn: () => apiFetch(`/students/${studentId}/mirror-external-payer/status`),
    enabled: enabled && !!studentId,
    retry: false,
  });
}

export function useMarkMirrorExternalPayer(studentId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body) => apiFetch(`/students/${studentId}/mirror-external-payer`, { method: 'PUT', body: JSON.stringify(body) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: keyOf(studentId) }),
  });
}

export function useUnmarkMirrorExternalPayer(studentId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ markId, reason }) =>
      apiFetch(`/students/${studentId}/mirror-external-payer/${markId}`, { method: 'DELETE', body: JSON.stringify({ reason }) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: keyOf(studentId) }),
  });
}
