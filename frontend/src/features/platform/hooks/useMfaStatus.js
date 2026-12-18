import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const MFA_STATUS_KEY = ['platform', 'mfa'];

export function useMfaStatus() {
  return useQuery({
    queryKey: MFA_STATUS_KEY,
    queryFn: () => apiFetch('/platform/mfa'),
  });
}
