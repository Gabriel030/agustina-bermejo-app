import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

function invalidateBoard(queryClient, id) {
  queryClient.invalidateQueries({ queryKey: ['exam-boards'] });
  queryClient.invalidateQueries({ queryKey: ['exam-boards', id, 'tribunal-changes'] });
}

export function useTribunalChanges(id) {
  return useQuery({
    queryKey: ['exam-boards', id, 'tribunal-changes'],
    queryFn: () => apiFetch(`/exam-boards/${id}/tribunal-changes`),
    enabled: !!id,
  });
}

export function useReplaceTribunal(id) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload) => apiFetch(`/exam-boards/${id}/tribunal`, { method: 'PUT', body: JSON.stringify(payload) }),
    onSuccess: () => invalidateBoard(queryClient, id),
  });
}

export function useUpdateBookAndFolio(id) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload) => apiFetch(`/exam-boards/${id}/book-and-folio`, { method: 'PUT', body: JSON.stringify(payload) }),
    onSuccess: () => invalidateBoard(queryClient, id),
  });
}

export function useCreateManualRegistration(id) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload) => apiFetch(`/exam-boards/${id}/manual-registrations`, { method: 'POST', body: JSON.stringify(payload) }),
    onSuccess: () => invalidateBoard(queryClient, id),
  });
}

export const CANDIDATE_SEARCH_MIN_LENGTH = 2;

export function useManualRegistrationCandidates(id, term) {
  const query = term.trim();
  return useQuery({
    queryKey: ['exam-boards', id, 'manual-registration-candidates', query],
    queryFn: () => apiFetch(`/exam-boards/${id}/manual-registration-candidates?query=${encodeURIComponent(query)}&page=0&size=25`),
    enabled: !!id && query.length >= CANDIDATE_SEARCH_MIN_LENGTH,
  });
}
