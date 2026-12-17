import { useQueries } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const SEGMENT_BY_TYPE = {
  curso: 'course-enrollments',
  carrera: 'program-enrollments',
};

export function useMyInstallments(enrollments) {
  const results = useQueries({
    queries: enrollments.map((enrollment) => {
      const segment = SEGMENT_BY_TYPE[enrollment.type];
      return {
        queryKey: ['me', segment, enrollment.id, 'invoices'],
        queryFn: () => apiFetch(`/me/${segment}/${enrollment.id}/invoices`),
      };
    }),
  });

  const installments = results.flatMap((result, index) => {
    const enrollment = enrollments[index];
    return (result.data?.invoices ?? []).map((invoice) => ({
      invoice,
      enrollmentType: enrollment.type,
      enrollmentId: enrollment.id,
      productName: result.data?.productName ?? enrollment.name,
    }));
  });

  return {
    installments,
    isLoading: results.some((result) => result.isLoading),
    isError: results.some((result) => result.isError),
    refetch: () => results.forEach((result) => result.isError && result.refetch()),
  };
}
