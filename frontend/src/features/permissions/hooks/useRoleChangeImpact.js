import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useRoleChangeImpact({ fromRoles, toRole, personId, enabled }) {
  return useQuery({
    queryKey: ['permissions', 'role-change-impact', { fromRoles, toRole, personId }],
    queryFn: () => apiFetch(`/staff/role-change-impact?fromRoles=${fromRoles.join()}&toRoles=${toRole}&personId=${personId}`),
    enabled: Boolean(enabled && fromRoles.length && toRole && personId),
    retry: false,
  });
}
