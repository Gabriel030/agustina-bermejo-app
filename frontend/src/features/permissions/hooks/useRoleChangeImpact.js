import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useRoleChangeImpact({ fromRole, toRole, personId, enabled }) {
  return useQuery({
    queryKey: ['permissions', 'role-change-impact', { fromRole, toRole, personId }],
    queryFn: () => apiFetch(`/staff/role-change-impact?fromRole=${fromRole}&toRole=${toRole}&personId=${personId}`),
    enabled: Boolean(enabled && fromRole && toRole && personId),
    retry: false,
  });
}
