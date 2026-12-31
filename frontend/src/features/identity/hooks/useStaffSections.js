import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useStaffSections(personId) {
  return useQuery({
    queryKey: ['staff', 'sections', personId],
    queryFn: () => apiFetch(`/staff/${personId}/sections`),
    enabled: Boolean(personId),
  });
}
