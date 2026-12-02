import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useStaffDirectory({ search = '', enabled = true } = {}) {
  const term = search.trim();
  return useQuery({
    queryKey: ['personal', { status: 'ACTIVE', search: term }],
    queryFn: () => apiFetch(`/staff?status=ACTIVE${term ? `&search=${encodeURIComponent(term)}` : ''}`),
    enabled,
  });
}

export function useStaffPerson(personId) {
  return useQuery({
    queryKey: ['personal', personId],
    queryFn: () => apiFetch(`/staff/${personId}`),
    enabled: Boolean(personId),
  });
}
