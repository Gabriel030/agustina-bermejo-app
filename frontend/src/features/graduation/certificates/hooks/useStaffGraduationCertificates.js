import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch, apiFetchBlob } from '@/api/client';

export const CERTIFICATES_KEY = ['graduation-certificates'];
export const CERTIFICATES_PAGE_SIZE = 10;

export function useEligibleGraduates({ kind, status, titleName, query, page, size = CERTIFICATES_PAGE_SIZE }) {
  const trimmedQuery = query.trim();
  const params = new URLSearchParams({ page: String(page - 1), size: String(size) });
  if (kind) params.set('kind', kind);
  if (status) params.set('status', status);
  if (titleName?.trim()) params.set('titleName', titleName.trim());
  if (trimmedQuery) params.set('query', trimmedQuery);
  return useQuery({
    queryKey: [...CERTIFICATES_KEY, 'eligible', kind ?? 'ALL', status ?? 'ALL', titleName ?? '', trimmedQuery, page, size],
    queryFn: () => apiFetch(`/graduation-certificates/eligible?${params}`),
    placeholderData: keepPreviousData,
  });
}

export function useIssueGraduationBatch() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (items) => apiFetch('/graduation-certificates/batch', { method: 'POST', body: JSON.stringify({ items }) }),
    onSettled: () => queryClient.invalidateQueries({ queryKey: CERTIFICATES_KEY }),
  });
}

export function usePreviewGraduationCertificate() {
  return useMutation({
    mutationFn: (item) => apiFetchBlob('/graduation-certificates/preview', { method: 'POST', body: JSON.stringify(item) }),
  });
}
