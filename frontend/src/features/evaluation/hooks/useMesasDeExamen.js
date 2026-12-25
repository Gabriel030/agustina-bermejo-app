import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch, apiFetchBlob } from '@/api/client';

export function useMesas(status) {
  const params = status ? `?status=${status}` : '';
  return useQuery({ queryKey: ['exam-boards', status ?? 'ALL'], queryFn: () => apiFetch(`/exam-boards${params}`) });
}

export function useMesa(id) {
  return useQuery({ queryKey: ['exam-boards', 'detalle', id], queryFn: () => apiFetch(`/exam-boards/${id}`), enabled: !!id });
}

export function useAnotados(id) {
  return useQuery({
    queryKey: ['exam-boards', id, 'registrations'],
    queryFn: () => apiFetch(`/exam-boards/${id}/registrations`),
    enabled: !!id,
  });
}

export function useInstructores() {
  return useQuery({ queryKey: ['instructors'], queryFn: () => apiFetch('/instructors') });
}

function invalidarMesa(queryClient, id) {
  queryClient.invalidateQueries({ queryKey: ['exam-boards', 'detalle', id] });
  queryClient.invalidateQueries({ queryKey: ['exam-boards', id, 'registrations'] });
  queryClient.invalidateQueries({ queryKey: ['exam-boards', id, 'grade-changes'] });
  queryClient.invalidateQueries({ queryKey: ['exam-boards', 'ALL'] });
}

export function useAsignarTribunal(id) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (instructorId) => apiFetch(`/exam-boards/${id}/tribunal`, { method: 'POST', body: JSON.stringify({ instructorId }) }),
    onSuccess: () => invalidarMesa(queryClient, id),
  });
}

export function useCerrarActa(id) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => apiFetch(`/exam-boards/${id}/close`, { method: 'POST' }),
    onSuccess: () => invalidarMesa(queryClient, id),
  });
}

export function useDarDeBajaInscripcion(id) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (registrationId) => apiFetch(`/exam-board-registrations/${registrationId}/withdraw`, { method: 'POST' }),
    onSuccess: () => invalidarMesa(queryClient, id),
  });
}

function invalidarListas(queryClient) {
  queryClient.invalidateQueries({ queryKey: ['exam-boards'] });
}

export function useReprogramarMesa(id) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload) => apiFetch(`/exam-boards/${id}/reschedule`, { method: 'POST', body: JSON.stringify(payload) }),
    onSuccess: () => {
      invalidarMesa(queryClient, id);
      invalidarListas(queryClient);
    },
  });
}

export function useSaveFinalGrades(id) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload) => apiFetch(`/exam-boards/${id}/final-grades`, { method: 'PUT', body: JSON.stringify(payload) }),
    onSettled: () => invalidarMesa(queryClient, id),
  });
}

export function useCancelarMesa(id) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (reason) => apiFetch(`/exam-boards/${id}/cancel`, { method: 'POST', body: JSON.stringify({ reason }) }),
    onSuccess: () => {
      invalidarMesa(queryClient, id);
      invalidarListas(queryClient);
    },
  });
}

export function useDescargarActaMesa(id) {
  return useMutation({
    mutationFn: (format = 'pdf') => apiFetchBlob(`/exam-boards/${id}/acta?format=${format}`),
  });
}

export function useQuitarMiembroTribunal(id) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (instructorId) => apiFetch(`/exam-boards/${id}/tribunal/${instructorId}`, { method: 'DELETE' }),
    onSuccess: () => invalidarMesa(queryClient, id),
  });
}

export function useReemplazarMiembroTribunal(id) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ instructorId, replacementInstructorId }) =>
      apiFetch(`/exam-boards/${id}/tribunal/${instructorId}`, { method: 'PUT', body: JSON.stringify({ replacementInstructorId }) }),
    onSuccess: () => invalidarMesa(queryClient, id),
  });
}

export function useCambiarCupoMesa(id) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (capacity) => apiFetch(`/exam-boards/${id}/capacity`, { method: 'PUT', body: JSON.stringify({ capacity }) }),
    onSuccess: () => {
      invalidarMesa(queryClient, id);
      invalidarListas(queryClient);
    },
  });
}

export function useReabrirMesa(id) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (reason) => apiFetch(`/exam-boards/${id}/reopen`, { method: 'POST', body: JSON.stringify({ reason }) }),
    onSuccess: () => {
      invalidarMesa(queryClient, id);
      invalidarListas(queryClient);
    },
  });
}
