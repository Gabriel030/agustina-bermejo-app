import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const SETTINGS_PATH = '/attendance/risk-threshold-settings';
export const RISK_THRESHOLD_SETTINGS_KEY = ['attendance', 'risk-threshold-settings'];

export function useRiskThresholdSettings() {
  return useQuery({
    queryKey: RISK_THRESHOLD_SETTINGS_KEY,
    queryFn: () => apiFetch(SETTINGS_PATH),
    retry: false,
  });
}

export function useSaveRiskThresholdSettings() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body) => apiFetch(SETTINGS_PATH, { method: 'PUT', body: JSON.stringify(body) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: RISK_THRESHOLD_SETTINGS_KEY }),
  });
}
