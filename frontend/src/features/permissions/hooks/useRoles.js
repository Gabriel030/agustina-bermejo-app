import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { registerRoleLabels } from '@/lib/activeRole';
import { PERMISSION_GRID_KEY } from '@/features/permissions/hooks/usePermissionGrid';

export const ROLES_KEY = ['roles'];

export function useRoles() {
  return useQuery({
    queryKey: ROLES_KEY,
    queryFn: () => apiFetch('/roles'),
    select: (response) => {
      registerRoleLabels(response.roles);
      return response.roles;
    },
    retry: (count, error) => error?.status !== 403 && count < 2,
  });
}

function useRoleMutation(request) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: request,
    onSettled: () =>
      Promise.all([
        queryClient.invalidateQueries({ queryKey: ROLES_KEY }),
        queryClient.invalidateQueries({ queryKey: PERMISSION_GRID_KEY }),
      ]),
  });
}

const rolePath = (code) => `/roles/${encodeURIComponent(code)}`;

export const useCreateRole = () => useRoleMutation((body) => apiFetch('/roles', { method: 'POST', body: JSON.stringify(body) }));

export const useUpdateRole = () => useRoleMutation(({ code, ...body }) => apiFetch(rolePath(code), { method: 'PATCH', body: JSON.stringify(body) }));

export const useRemoveRole = () => useRoleMutation(({ code, reason }) => apiFetch(rolePath(code), { method: 'DELETE', body: JSON.stringify({ reason }) }));

export const useRestoreRoleBase = () => useRoleMutation(({ code, ...body }) => apiFetch(`${rolePath(code)}/restore-base`, { method: 'POST', body: JSON.stringify(body) }));
