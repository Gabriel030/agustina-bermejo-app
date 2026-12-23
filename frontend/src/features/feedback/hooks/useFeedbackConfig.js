import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useFeedbackConfig() {
  return useQuery({ queryKey: ['me', 'feedback-config'], queryFn: () => apiFetch('/me/feedback-config') });
}
