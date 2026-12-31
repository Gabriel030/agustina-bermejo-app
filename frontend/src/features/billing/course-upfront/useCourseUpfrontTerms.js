import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const termsKey = (invoiceId) => ['me', 'invoices', invoiceId, 'course-upfront-terms'];

export function useCourseUpfrontTerms(invoiceId) {
  return useQuery({
    queryKey: termsKey(invoiceId),
    queryFn: () => apiFetch(`/me/invoices/${invoiceId}/course-upfront-terms`),
  });
}

export function useAcceptCourseUpfrontTerms(invoiceId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (termsVersion) =>
      apiFetch(`/me/invoices/${invoiceId}/course-upfront-terms`, {
        method: 'POST',
        body: JSON.stringify({ termsAccepted: true, termsVersion }),
      }),
    onSuccess: (terms) => queryClient.setQueryData(termsKey(invoiceId), terms),
  });
}

export function isAcceptancePending(terms) {
  return Boolean(terms?.required && !terms.acceptedAt);
}
