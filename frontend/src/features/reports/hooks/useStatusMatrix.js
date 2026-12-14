import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { STATUS_MATRIX_PAGE_SIZE, statusMatrixSearchParams } from '@/features/reports/lib/statusMatrix';

export function useStatusMatrix(filters, search, page) {
  const query = statusMatrixSearchParams(filters, search);
  query.set('page', String(page - 1));
  query.set('size', String(STATUS_MATRIX_PAGE_SIZE));
  return useQuery({
    queryKey: ['reports', 'status-matrix', query.toString()],
    queryFn: () => apiFetch(`/reports/status-matrix?${query}`),
    enabled: Boolean(filters.planId),
    placeholderData: keepPreviousData,
  });
}
