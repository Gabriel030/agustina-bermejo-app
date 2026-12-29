import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { describeError } from '@/api/describeError';
import { toast } from '@/components/ui/toast-store';

export function useWithdrawStudent(studentId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ reason, detail }) =>
      apiFetch(`/students/${studentId}/withdraw`, {
        method: 'POST',
        body: JSON.stringify({ reason, detail }),
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['alumno', studentId], exact: true });
      queryClient.invalidateQueries({ queryKey: ['alumnos'], refetchType: 'none' });
    },
  });
}

export function useReactivateStudent(studentId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (reason) =>
      apiFetch(`/students/${studentId}/reactivate`, {
        method: 'POST',
        body: JSON.stringify({ reason }),
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['alumno', studentId], exact: true });
      queryClient.invalidateQueries({ queryKey: ['alumnos'], refetchType: 'none' });
    },
  });
}

export function useResetStudentPassword(studentId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () =>
      apiFetch(`/students/${studentId}/reset-password`, { method: 'POST' }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['alumno', studentId], exact: true });
      queryClient.invalidateQueries({ queryKey: ['alumnos'] });
    },
  });
}

export function useResendStudentInvitation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (studentId) =>
      apiFetch(`/students/${studentId}/reset-password`, { method: 'POST' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['alumnos'] }),
  });
}

export function useResendStudentVerification() {
  return useMutation({
    mutationFn: (studentId) =>
      apiFetch(`/students/${studentId}/email-verification/resend`, { method: 'POST' }),
    onSuccess: () => toast.success('Enlace de verificación reenviado'),
    onError: (error) => toast.error(describeError(error).message),
  });
}
