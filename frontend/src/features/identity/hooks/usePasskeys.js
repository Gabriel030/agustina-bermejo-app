import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const PASSKEYS_KEY = ['me', 'passkeys'];
export const PASSKEY_AVAILABILITY_KEY = ['auth', 'passkey', 'availability'];

function send(method, path, body) {
  return apiFetch(path, { method, body: body === undefined ? undefined : JSON.stringify(body) });
}

export function usePasskeyAvailability() {
  return useQuery({ queryKey: PASSKEY_AVAILABILITY_KEY, queryFn: () => apiFetch('/auth/passkey/availability'), staleTime: 5 * 60 * 1000, retry: false });
}

export function usePasskeys({ enabled = true } = {}) {
  return useQuery({ queryKey: PASSKEYS_KEY, queryFn: () => apiFetch('/me/passkeys'), enabled, retry: false });
}

export function useStartPasskeyRegistration() {
  return useMutation({ mutationFn: (currentPassword) => send('POST', '/me/passkeys/registration/options', { currentPassword: currentPassword || null }) });
}

function usePasskeysMutation(mutationFn) {
  const queryClient = useQueryClient();
  return useMutation({ mutationFn, onSuccess: () => queryClient.invalidateQueries({ queryKey: PASSKEYS_KEY }) });
}

export function useVerifyPasskeyRegistration() {
  return usePasskeysMutation(({ challengeId, credential, deviceName }) => send('POST', '/me/passkeys/registration/verify', { challengeId, credential, deviceName }));
}

export function useRenamePasskey() {
  return usePasskeysMutation(({ id, deviceName }) => send('PATCH', `/me/passkeys/${id}`, { deviceName }));
}

export function useRemovePasskey() {
  return usePasskeysMutation((id) => send('DELETE', `/me/passkeys/${id}`));
}

export function useUpdatePasskeySettings() {
  return usePasskeysMutation(({ requireMfaCode, currentPassword }) => send('PUT', '/me/passkeys/settings', { requireMfaCode, currentPassword: currentPassword || null }));
}
