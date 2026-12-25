import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const EXAM_BOARD_SETTINGS_KEY = ['institution', 'exam-board-settings'];

export function useExamBoardSettings({ enabled }) {
  return useQuery({ queryKey: EXAM_BOARD_SETTINGS_KEY, queryFn: () => apiFetch('/exam-board-settings'), enabled, retry: false });
}

export function useSaveExamBoardSettings() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload) => apiFetch('/exam-board-settings', { method: 'PUT', body: JSON.stringify(payload) }),
    onSuccess: (saved) => queryClient.setQueryData(EXAM_BOARD_SETTINGS_KEY, saved),
  });
}
