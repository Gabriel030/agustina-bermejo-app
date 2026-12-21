import { useQueries } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useProgramEnrollmentStandings(enrollments, { enabled = true } = {}) {
  return useQueries({
    queries: (enrollments ?? []).map((enrollment) => ({
      queryKey: ['program-enrollments', enrollment.id, 'payment-standing'],
      queryFn: () => apiFetch(`/program-enrollments/${enrollment.id}/payment-standing`),
      enabled,
      retry: false,
    })),
  });
}
