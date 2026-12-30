import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const PATH = '/billing-configuration/EXAM_RIGHT/topics/EXAM_RIGHT';

export function useExamRightVersions() {
  return useQuery({ queryKey: ['exam-right', 'versions'], queryFn: () => apiFetch(`${PATH}/versions`) });
}

export function useSubmitExamRight() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload) => apiFetch(`${PATH}/changes`, { method: 'POST', body: JSON.stringify(payload) }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['exam-right'] });
      queryClient.invalidateQueries({ queryKey: ['authorization-requests'] });
    },
  });
}
