import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useRoleChangeImpact({ fromRoles, toRoles, personId, enabled }) {
  return useQuery({
    queryKey: ['permissions', 'role-change-impact', { fromRoles, toRoles, personId }],
    queryFn: () => apiFetch(`/staff/role-change-impact?fromRoles=${fromRoles.join()}&toRoles=${toRoles.join()}&personId=${personId}`),
    enabled: Boolean(enabled && fromRoles.length && toRoles.length && personId),
    retry: false,
  });
}
