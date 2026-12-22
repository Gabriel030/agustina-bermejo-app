import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const SETUP_STATUS_KEY = ['onboarding', 'setup-status'];

export function useSetupStatus({ enabled = true } = {}) {
  return useQuery({
    queryKey: SETUP_STATUS_KEY,
    queryFn: () => apiFetch('/onboarding/setup-status'),
    enabled,
  });
}
