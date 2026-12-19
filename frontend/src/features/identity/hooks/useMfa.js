import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const MFA_STATUS_KEY = ['me', 'mfa'];

function post(path, body) {
  return apiFetch(path, { method: 'POST', body: JSON.stringify(body) });
}

export function useMfaStatus() {
  return useQuery({ queryKey: MFA_STATUS_KEY, queryFn: () => apiFetch('/me/mfa') });
}

export function useStartMfaEnrollment() {
  return useMutation({ mutationFn: (currentPassword) => post('/me/mfa/enrollment/start', { currentPassword: currentPassword || null }) });
}

function useStatusMutation(mutationFn) {
  const queryClient = useQueryClient();
  return useMutation({ mutationFn, onSuccess: () => queryClient.invalidateQueries({ queryKey: MFA_STATUS_KEY }) });
}

export function useConfirmMfaEnrollment() {
  return useStatusMutation((code) => post('/me/mfa/enrollment/confirm', { code }));
}

export function useDisableMfa() {
  return useStatusMutation(({ currentPassword, code }) => post('/me/mfa/disable', { currentPassword: currentPassword || null, code }));
}

export function useRegenerateMfaRecoveryCodes() {
  return useStatusMutation((code) => post('/me/mfa/recovery-codes/regenerate', { code }));
}
