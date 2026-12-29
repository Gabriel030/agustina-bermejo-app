import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const AFFECTED_QUERIES = {
  courses: [['admin-courses'], ['admin-course'], ['curso'], ['catalog']],
  programs: [['programs'], ['programa'], ['catalog']],
};

export function useOfferingImage(resource, id) {
  const queryClient = useQueryClient();
  const onSuccess = () =>
    Promise.all(AFFECTED_QUERIES[resource].map((queryKey) => queryClient.invalidateQueries({ queryKey })));
  const upload = useMutation({
    mutationFn: (file) => {
      const body = new FormData();
      body.append('file', file);
      return apiFetch(`/${resource}/${id}/image`, { method: 'PUT', body });
    },
    onSuccess,
  });
  const remove = useMutation({
    mutationFn: () => apiFetch(`/${resource}/${id}/image`, { method: 'DELETE' }),
    onSuccess,
  });
  return { upload, remove };
}
