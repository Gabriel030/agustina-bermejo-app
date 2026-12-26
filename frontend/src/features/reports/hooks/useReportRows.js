import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useReportRows({ reportPath, query, page, pageSize, enabled }) {
  const pageQuery = new URLSearchParams(query);
  pageQuery.set('page', String(page - 1));
  pageQuery.set('size', String(pageSize));
  return useQuery({
    queryKey: ['reports', reportPath, pageQuery.toString()],
    queryFn: () => apiFetch(`/reports/${reportPath}?${pageQuery}`),
    enabled,
    placeholderData: keepPreviousData,
  });
}
