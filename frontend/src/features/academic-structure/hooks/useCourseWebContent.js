import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const queryKey = (courseId) => ['course-web-content', String(courseId)];

export function useCourseWebContent(courseId) {
  return useQuery({
    queryKey: queryKey(courseId),
    queryFn: () => apiFetch(`/courses/${courseId}/web-content`),
  });
}

export function useUpdateCourseWebContent(courseId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body) => apiFetch(`/courses/${courseId}/web-content`, { method: 'PUT', body: JSON.stringify(body) }),
    onSuccess: (saved) => queryClient.setQueryData(queryKey(courseId), saved),
  });
}
