import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { attendanceRiskListQuery, attendanceRiskScopeQuery } from '@/features/attendance/lib/attendanceRiskList';

export function useAttendanceRiskList(filters) {
  return useQuery({
    queryKey: ['analytics', 'attendance-risk', 'list', filters],
    queryFn: () => apiFetch(`/analytics/attendance-risk?${attendanceRiskListQuery(filters)}`),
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
