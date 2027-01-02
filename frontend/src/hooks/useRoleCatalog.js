import { useCallback, useMemo } from 'react';
import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { useCan } from '@/hooks/useCan';
import { ROLE_LABELS, registerRoleLabels, roleLabel } from '@/lib/activeRole';

export function useRoleCatalog({ enabled = true } = {}) {
  const canRead = useCan('identity.read_staff');
  const { data } = useQuery({ queryKey: ['roles'], queryFn: () => apiFetch('/roles'), enabled: canRead && enabled, retry: false });
  const roles = useMemo(() => data?.roles ?? [], [data]);
  registerRoleLabels(roles);
  const customRoles = useMemo(() => roles.filter((role) => !role.system), [roles]);
  const labelOf = useCallback(
    (code) => ROLE_LABELS[code] ?? roles.find((role) => role.code === code)?.label ?? roleLabel(code),
    [roles],
  );
  return { roles, customRoles, labelOf };
}
