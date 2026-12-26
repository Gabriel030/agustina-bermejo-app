import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const examBoardGradeChangesKey = (boardId) => ['exam-boards', boardId, 'grade-changes'];

function invalidateBoardGrades(queryClient, boardId) {
  queryClient.invalidateQueries({ queryKey: examBoardGradeChangesKey(boardId) });
  queryClient.invalidateQueries({ queryKey: ['exam-boards', boardId, 'registrations'] });
}

export function useExamBoardGradeChanges(boardId) {
  return useQuery({
    queryKey: examBoardGradeChangesKey(boardId),
    queryFn: () => apiFetch(`/exam-boards/${boardId}/grade-changes`),
    enabled: Boolean(boardId),
  });
}

export function useCorrectClosedFinalGrade(boardId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ registrationId, newScore, reason }) =>
      apiFetch(`/exam-boards/${boardId}/registrations/${registrationId}/final-correction`, {
        method: 'POST',
        body: JSON.stringify({ newScore, reason }),
      }),
    onSuccess: () => invalidateBoardGrades(queryClient, boardId),
  });
}

export function useAuthorizeGradeChange(boardId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (changeId) => apiFetch(`/exam-boards/${boardId}/grade-changes/${changeId}/authorize`, { method: 'POST' }),
    onSuccess: () => invalidateBoardGrades(queryClient, boardId),
  });
}

export function useRejectGradeChange(boardId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ changeId, reason }) =>
      apiFetch(`/exam-boards/${boardId}/grade-changes/${changeId}/reject`, { method: 'POST', body: JSON.stringify({ reason }) }),
    onSuccess: () => invalidateBoardGrades(queryClient, boardId),
  });
}
