import { useSaveUiState, useUiState } from '@/features/onboarding/hooks/useUiState';

export const PRIMEROS_PASOS_KEY = 'onboarding.primeros-pasos';

export function usePrimerosPasosState({ enabled = true } = {}) {
  return useUiState(PRIMEROS_PASOS_KEY, { enabled });
}

export function useSavePrimerosPasosState() {
  return useSaveUiState(PRIMEROS_PASOS_KEY);
}
