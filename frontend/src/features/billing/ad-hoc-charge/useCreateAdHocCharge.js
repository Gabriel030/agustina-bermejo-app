import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { invalidateCashPaymentAffectedQueries } from '@/features/billing/hooks/studentQueryKeys';

const ENROLLMENT_PATHS = { PROGRAM: 'program-enrollments', COURSE: 'course-enrollments' };
const OFFERING_PATHS = { PROGRAM: 'programs', COURSE: 'courses' };

export function useOfferingSubjects(enrollment, { enabled }) {
  return useQuery({
    queryKey: ['ad-hoc-charge-subjects', enrollment?.enrollmentType, enrollment?.productId],
    queryFn: () => apiFetch(`/${OFFERING_PATHS[enrollment.enrollmentType]}/${enrollment.productId}/subjects?status=ACTIVE`),
    enabled: enabled && Boolean(enrollment?.productId),
  });
}

export function useCreateAdHocCharge(studentId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ enrollment, body, idempotencyKey }) =>
      apiFetch(`/${ENROLLMENT_PATHS[enrollment.enrollmentType]}/${enrollment.enrollmentId}/invoices/ad-hoc`, {
        method: 'POST',
        headers: { 'Idempotency-Key': idempotencyKey },
        body: JSON.stringify(body),
      }),
    onSettled: () => invalidateCashPaymentAffectedQueries(queryClient, studentId),
  });
}
