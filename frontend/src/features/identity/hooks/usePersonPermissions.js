import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const personPermissionsKey = (personId, role) => ['staff', String(personId), 'permissions', role];

const retryUnlessForbidden = (count, error) => error?.status !== 403 && count < 2;

export const personPermissionsQuery = (personId, role) => ({
  queryKey: personPermissionsKey(personId, role),
  queryFn: () => apiFetch(`/staff/${personId}/permissions?role=${encodeURIComponent(role)}`),
  retry: retryUnlessForbidden,
  enabled: Boolean(role),
});

export function usePersonPermissions(personId, role) {
  return useQuery(personPermissionsQuery(personId, role));
}

function sendOperation(personId, role, reason, operation) {
  const base = `/staff/${personId}/permissions`;
  if (operation.type === 'revoke') {
    return apiFetch(`${base}/${operation.extensionId}`, { method: 'DELETE', body: JSON.stringify({ reason }) });
  }
  return apiFetch(base, {
    method: 'POST',
    body: JSON.stringify({
      role,
      permission: operation.permission,
      effect: operation.effect,
      reason,
      expiresAt: operation.expiresAt,
      sensitiveConfirmed: operation.sensitiveConfirmed,
    }),
  });
}

export function useSavePersonPermissions(personId, role) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async ({ operations, reason, restore, sensitiveConfirmed }) => {
      if (restore) {
        await apiFetch(`/staff/${personId}/permissions/restore`, {
          method: 'POST',
          body: JSON.stringify({ role, reason, sensitiveConfirmed }),
        });
        return;
      }
      for (const operation of operations) {
        await sendOperation(personId, role, reason, operation);
      }
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: personPermissionsKey(personId, role) }),
  });
}
