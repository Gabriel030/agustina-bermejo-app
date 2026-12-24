import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const OWN_KEY = ['me', 'billing-recipient'];
const studentKey = (studentId) => ['students', studentId, 'billing-recipient'];

export function useOwnBillingRecipient({ enabled = true } = {}) {
  return useQuery({
    queryKey: OWN_KEY,
    queryFn: () => apiFetch('/me/billing-recipient'),
    enabled,
  });
}

export function useChangeOwnBillingRecipient() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body) => apiFetch('/me/billing-recipient', { method: 'PUT', body: JSON.stringify(body) }),
    onSuccess: (recipient) => queryClient.setQueryData(OWN_KEY, recipient),
  });
}

export function useStudentBillingRecipient(studentId, { enabled = true } = {}) {
  return useQuery({
    queryKey: studentKey(studentId),
    queryFn: () => apiFetch(`/students/${studentId}/billing-recipient`),
    enabled: enabled && !!studentId,
  });
}

export function useStudentBillingRecipientHistory(studentId, { enabled = true } = {}) {
  return useQuery({
    queryKey: [...studentKey(studentId), 'history'],
    queryFn: () => apiFetch(`/students/${studentId}/billing-recipient/history`),
    enabled: enabled && !!studentId,
  });
}

export function useChangeStudentBillingRecipient(studentId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body) => apiFetch(`/students/${studentId}/billing-recipient`, { method: 'PUT', body: JSON.stringify(body) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: studentKey(studentId) }),
  });
}
