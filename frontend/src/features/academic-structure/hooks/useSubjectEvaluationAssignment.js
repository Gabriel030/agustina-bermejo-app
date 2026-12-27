import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const ASSIGNMENT_PATH = '/subjects/evaluation-scheme-assignments';

function requestAssignment(path, { subjectIds, evaluationSchemeId }) {
  return apiFetch(`${ASSIGNMENT_PATH}${path}`, {
    method: 'POST',
    body: JSON.stringify({ subjectIds, evaluationSchemeId }),
  });
}

export function useSubjectEvaluationAssignmentPreview({ subjectIds, evaluationSchemeId }) {
  return useQuery({
    queryKey: ['subjects', 'evaluation-scheme-assignment-preview', evaluationSchemeId, subjectIds],
    queryFn: () => requestAssignment('/preview', { subjectIds, evaluationSchemeId }),
  });
}

export function useAssignSubjectEvaluationScheme() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ subjectIds, evaluationSchemeId }) => requestAssignment('', { subjectIds, evaluationSchemeId }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['subjects'] }),
  });
}
