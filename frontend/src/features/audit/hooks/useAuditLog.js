import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { DEFAULT_PAGE_SIZE } from '@/lib/pagination';
import { apiFetch } from '@/api/client';

export const AUDIT_LOG_PAGE_SIZE = DEFAULT_PAGE_SIZE;

export function useAuditLog(endpoint, filters, page) {
  return useQuery({
    queryKey: ['audit-log', endpoint, filters, page],
    queryFn: () => {
      const params = new URLSearchParams({ page: String(page - 1), size: String(AUDIT_LOG_PAGE_SIZE) });
      filters.actions?.forEach((action) => params.append('action', action));
      filters.roles?.forEach((role) => params.append('actorRole', role));
      filters.entityTypes?.forEach((entityType) => params.append('entityType', entityType));
      if (filters.entityTypes?.length === 1 && filters.entityId) params.set('entityId', filters.entityId);
      if (filters.actorPersonId) params.set('actorPersonId', filters.actorPersonId);
      if (filters.actorName) params.set('actorName', filters.actorName);
      if (filters.q) params.set('q', filters.q);
      if (filters.reason) params.set('reason', filters.reason);
      if (filters.from) params.set('from', filters.from);
      if (filters.to) params.set('to', filters.to);
      if (filters.sort) params.set('sort', filters.sort);
      return apiFetch(`${endpoint}?${params}`);
    },
    placeholderData: keepPreviousData,
    retry: (count, error) => error?.status !== 403 && count < 2,
  });
}
