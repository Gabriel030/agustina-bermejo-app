import { useMemo } from 'react';
import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const PERMISSIONS_STALE_TIME_MS = 30_000;

export const MY_PERMISSIONS_KEY = ['me', 'permissions'];

export const myPermissionsQuery = {
  queryKey: MY_PERMISSIONS_KEY,
  queryFn: () => apiFetch('/me/permissions'),
  staleTime: PERMISSIONS_STALE_TIME_MS,
  retry: 1,
};

export function useMyPermissions({ enabled = true } = {}) {
  const query = useQuery({ ...myPermissionsQuery, enabled });
  const codes = query.data?.permissionCodes;
  const permissionCodes = useMemo(() => (Array.isArray(codes) ? new Set(codes) : null), [codes]);
  return { permissionCodes, isLoading: enabled && query.isLoading, isError: enabled && query.isError, refetch: query.refetch };
}
