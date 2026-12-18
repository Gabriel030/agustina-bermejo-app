import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import {
  ATTENDANCE_RISK_MAX_REQUESTS,
  ATTENDANCE_RISK_REQUEST_SIZE,
  attendanceRiskListQuery,
  attendanceRiskScopeQuery,
} from '@/features/attendance/lib/attendanceRiskList';

async function fetchWholeList(filters) {
  const first = await apiFetch(`/analytics/attendance-risk?${attendanceRiskListQuery({ ...filters, page: 0 })}`);
  const totalPages = Math.min(Math.ceil(first.totalElements / ATTENDANCE_RISK_REQUEST_SIZE), ATTENDANCE_RISK_MAX_REQUESTS);
  const rest = await Promise.all(
    Array.from({ length: Math.max(0, totalPages - 1) }, (_, index) =>
      apiFetch(`/analytics/attendance-risk?${attendanceRiskListQuery({ ...filters, page: index + 1 })}`),
    ),
  );
  const items = [first, ...rest].flatMap((page) => page.items);
  return { items, totalElements: first.totalElements, truncated: items.length < first.totalElements };
}

export function useAttendanceRiskList(filters) {
  return useQuery({
    queryKey: ['analytics', 'attendance-risk', 'list', filters],
    queryFn: () => fetchWholeList(filters),
    placeholderData: keepPreviousData,
  });
}

export function useAttendanceRiskCount(scope = {}) {
  const query = attendanceRiskScopeQuery(scope);
  return useQuery({
    queryKey: ['analytics', 'attendance-risk', 'count', scope],
    queryFn: () => apiFetch(`/analytics/attendance-risk/count${query ? `?${query}` : ''}`),
    placeholderData: keepPreviousData,
  });
}
