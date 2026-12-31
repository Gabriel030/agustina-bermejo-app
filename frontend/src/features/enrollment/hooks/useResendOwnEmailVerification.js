import { useMutation } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useResendOwnEmailVerification() {
  return useMutation({
    mutationFn: () => apiFetch('/me/email-verification/resend', { method: 'POST' }),
  });
}
