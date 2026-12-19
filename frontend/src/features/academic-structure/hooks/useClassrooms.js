import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useClassrooms({ includeInactive = false } = {}) {
  return useQuery({
    queryKey: ['classrooms', { includeInactive }],
    queryFn: () => apiFetch(includeInactive ? '/classrooms?includeInactive=true' : '/classrooms'),
  });
}

function useClassroomMutation(mutationFn) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['classrooms'] }),
  });
}

export function useCreateClassroom() {
  return useClassroomMutation((body) => apiFetch('/classrooms', { method: 'POST', body: JSON.stringify(body) }));
}

export function useUpdateClassroom() {
  return useClassroomMutation(({ id, ...body }) => apiFetch(`/classrooms/${id}`, { method: 'PUT', body: JSON.stringify(body) }));
}

export function useDeactivateClassroom() {
  return useClassroomMutation((id) => apiFetch(`/classrooms/${id}/deactivate`, { method: 'POST' }));
}

export function useReactivateClassroom() {
  return useClassroomMutation((id) => apiFetch(`/classrooms/${id}/reactivate`, { method: 'POST' }));
}

export function useClassroomsAvailability({ termId, dayOfWeek, startTime, endTime, seats }) {
  const enabled = !!(termId && dayOfWeek && startTime && endTime);
  const params = new URLSearchParams({ dayOfWeek, startTime, endTime });
  if (seats) params.set('seats', seats);
  return useQuery({
    queryKey: ['classrooms-availability', termId, dayOfWeek, startTime, endTime, seats ?? null],
    queryFn: () => apiFetch(`/terms/${termId}/classrooms/availability?${params}`),
    enabled,
  });
}

export function useClassroomOccupancy({ classroomId, termId, from, to }) {
  const params = new URLSearchParams({ termId });
  if (from) params.set('from', from);
  if (to) params.set('to', to);
  return useQuery({
    queryKey: ['classroom-occupancy', classroomId, termId, from ?? null, to ?? null],
    queryFn: () => apiFetch(`/classrooms/${classroomId}/occupancy?${params}`),
    enabled: !!(classroomId && termId),
  });
}
