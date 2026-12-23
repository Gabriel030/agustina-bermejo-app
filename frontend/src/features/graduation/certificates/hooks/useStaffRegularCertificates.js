import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const REQUESTS_KEY = ['regular-certificate-requests'];
const CERTIFICATES_KEY = ['regular-certificates'];

const PENDING_OUTCOMES = ['PENDING_STAFF', 'PENDING_APPROVAL'];

async function fetchPendingRegularRequests() {
  const lists = await Promise.all(PENDING_OUTCOMES.map((outcome) => apiFetch(`/regular-certificate-requests?outcome=${outcome}`)));
  return lists.flat().sort((first, second) => (second.requestedAt ?? '').localeCompare(first.requestedAt ?? ''));
}

export function usePendingRegularRequests() {
  return useQuery({
    queryKey: [...REQUESTS_KEY, 'pending'],
    queryFn: fetchPendingRegularRequests,
  });
}

export function useIssuedRegularCertificates() {
  return useQuery({
    queryKey: CERTIFICATES_KEY,
    queryFn: () => apiFetch('/regular-certificates'),
  });
}

function useInvalidatingMutation(mutationFn) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSettled: () => {
      queryClient.invalidateQueries({ queryKey: REQUESTS_KEY });
      queryClient.invalidateQueries({ queryKey: CERTIFICATES_KEY });
    },
  });
}

export function useIssueRegularCertificate() {
  return useInvalidatingMutation(({ kind, enrollmentId, standingEvidence, exceptionId }) =>
    apiFetch('/regular-certificates', {
      method: 'POST',
      body: JSON.stringify({
        kind,
        enrollmentId,
        standingConfirmed: true,
        standingEvidence: standingEvidence ?? '',
        ...(exceptionId ? { exceptionId } : {}),
      }),
    }),
  );
}

export function useRejectRegularRequest() {
  return useInvalidatingMutation(({ requestId, reason }) =>
    apiFetch(`/regular-certificate-requests/${requestId}/reject`, { method: 'POST', body: JSON.stringify({ reason }) }),
  );
}

export function useRevokeRegularCertificate() {
  return useInvalidatingMutation(({ certificateId, reason }) =>
    apiFetch(`/regular-certificates/${certificateId}/revoke`, { method: 'POST', body: JSON.stringify({ reason }) }),
  );
}
