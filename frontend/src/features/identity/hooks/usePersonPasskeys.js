import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

function personPasskeysKey(ownerPath) {
  return ['person-passkeys', ownerPath];
}

export function usePersonPasskeys(ownerPath, { enabled = true } = {}) {
  return useQuery({ queryKey: personPasskeysKey(ownerPath), queryFn: () => apiFetch(`${ownerPath}/passkeys`), enabled, retry: false });
}

export function useRevokePersonPasskeys(ownerPath) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (reason) => apiFetch(`${ownerPath}/passkeys`, { method: 'DELETE', body: JSON.stringify({ reason }) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: personPasskeysKey(ownerPath) }),
  });
}
