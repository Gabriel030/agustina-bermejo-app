import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useReportCatalog() {
  return useQuery({
    queryKey: ['reports', 'catalog'],
    queryFn: () => apiFetch('/reports/catalog'),
  });
}
