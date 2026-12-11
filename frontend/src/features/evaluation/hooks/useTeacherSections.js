import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const TEACHER_SECTIONS_PAGE_SIZE = 10;

function buildQuery({ q, career, pending, sort, page }, withCurrentFilters) {
  const params = new URLSearchParams();
  if (q) params.set('q', q);
  if (withCurrentFilters) {
    if (career) params.set('career', career);
    if (pending) params.set('pending', pending);
    if (sort) params.set('sort', sort);
  }
  params.set('page', String(Math.max(0, page - 1)));
  params.set('size', String(TEACHER_SECTIONS_PAGE_SIZE));
  return params.toString();
}

export function useTeacherCurrentSections(filters, enabled = true) {
  return useQuery({
    queryKey: ['me', 'teaching-sections', 'current', filters],
    queryFn: () => apiFetch(`/me/teaching-sections/current?${buildQuery(filters, true)}`),
    placeholderData: keepPreviousData,
    enabled,
  });
}

export function useTeacherHistorySections(filters, enabled = true) {
  return useQuery({
    queryKey: ['me', 'teaching-sections', 'history', { q: filters.q, page: filters.page }],
    queryFn: () => apiFetch(`/me/teaching-sections/history?${buildQuery(filters, false)}`),
    placeholderData: keepPreviousData,
    enabled,
  });
}
