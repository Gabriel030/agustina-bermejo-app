import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const ownExceptionKey = (enrollmentId) => ['me', 'certificate-exceptions', enrollmentId];

export function useOwnCertificateException(enrollmentId, { enabled = true } = {}) {
  return useQuery({
    queryKey: ownExceptionKey(enrollmentId),
    queryFn: () => apiFetch(`/me/certificate-exceptions?enrollmentId=${enrollmentId}`),
    enabled: enabled && Boolean(enrollmentId),
  });
}

export function useRequestOwnCertificateException(enrollmentId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (request) =>
      apiFetch('/me/certificate-exceptions', {
        method: 'POST',
        body: JSON.stringify({ enrollmentId, ...request }),
      }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ownExceptionKey(enrollmentId) }),
  });
}
