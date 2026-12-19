import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const INSTITUTE_FEATURE_CHANGES_KEY = ['platform', 'institutes', 'feature-changes'];

export function useInstituteFeatureChanges(instituteId, page) {
  return useQuery({
    queryKey: [...INSTITUTE_FEATURE_CHANGES_KEY, instituteId, page],
    queryFn: () => apiFetch(`/platform/institutes/${instituteId}/feature-changes?page=${page}&size=10`),
    placeholderData: (previous) => previous,
  });
}
