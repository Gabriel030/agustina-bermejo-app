import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const GRADE_ROUNDING_KEY = ['evaluation', 'grade-rounding'];

function overviewPath(subjectId) {
  return subjectId == null ? '/grade-rounding/institute' : `/subjects/${subjectId}/grade-rounding`;
}

function changePath(subjectId, effectiveFromYear) {
  return subjectId == null ? `/grade-rounding/institute/${effectiveFromYear}` : `/subjects/${subjectId}/grade-rounding/${effectiveFromYear}`;
}

export function useGradeRounding({ subjectId = null, enabled = true } = {}) {
  return useQuery({
    queryKey: [...GRADE_ROUNDING_KEY, subjectId ?? 'institute'],
    queryFn: () => apiFetch(overviewPath(subjectId)),
    enabled,
    retry: false,
  });
}

export function useChangeGradeRounding({ subjectId = null } = {}) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ effectiveFromYear, ...payload }) => apiFetch(changePath(subjectId, effectiveFromYear), { method: 'PUT', body: JSON.stringify(payload) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: GRADE_ROUNDING_KEY }),
  });
}
