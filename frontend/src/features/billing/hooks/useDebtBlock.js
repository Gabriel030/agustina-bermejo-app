import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const RULES_KEY = ['debt-block-rules'];

function exceptionsKey(studentId) {
  return ['students', studentId, 'debt-block-exceptions'];
}

export function useDebtBlockRules({ enabled = true } = {}) {
  return useQuery({ queryKey: RULES_KEY, queryFn: () => apiFetch('/debt-block-rules'), enabled });
}

export function useChangeDebtBlockRule() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ context, payload }) =>
      apiFetch(`/debt-block-rules/${context}`, { method: 'PUT', body: JSON.stringify(payload) }),
    onSettled: () => queryClient.invalidateQueries({ queryKey: RULES_KEY }),
  });
}

export function useDebtBlockExceptions(studentId, { enabled = true } = {}) {
  return useQuery({
    queryKey: exceptionsKey(studentId),
    queryFn: () => apiFetch(`/students/${studentId}/debt-block-exceptions`),
    enabled: enabled && !!studentId,
  });
}

export function useGrantDebtBlockException(studentId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload) =>
      apiFetch(`/students/${studentId}/debt-block-exceptions`, { method: 'POST', body: JSON.stringify(payload) }),
    onSettled: () => queryClient.invalidateQueries({ queryKey: exceptionsKey(studentId) }),
  });
}

export function useRevokeDebtBlockException(studentId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, reason }) =>
      apiFetch(`/debt-block-exceptions/${id}/revoke`, { method: 'POST', body: JSON.stringify({ reason }) }),
    onSettled: () => queryClient.invalidateQueries({ queryKey: exceptionsKey(studentId) }),
  });
}

export function useChangeSubjectDebtBlock() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ subjectId, payload }) => apiFetch(`/subjects/${subjectId}/debt-block`, { method: 'PUT', body: JSON.stringify(payload) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['subjects'] }),
  });
}
