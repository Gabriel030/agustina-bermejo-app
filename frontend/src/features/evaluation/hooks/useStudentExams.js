import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useMesasDisponibles(subjectId) {
  return useQuery({
    queryKey: ['me', 'exam-boards', subjectId],
    queryFn: () => apiFetch(`/me/exam-boards?subjectId=${subjectId}`),
    enabled: !!subjectId,
  });
}

export function useExamBoardRegistrationEligibility({ examBoardId, programSectionEnrollmentId }) {
  return useQuery({
    queryKey: ['me', 'exam-boards', 'registration-eligibility', examBoardId, programSectionEnrollmentId],
    queryFn: () =>
      apiFetch(`/me/exam-boards/registration-eligibility?examBoardId=${examBoardId}&programSectionEnrollmentId=${programSectionEnrollmentId}`),
    enabled: !!examBoardId && !!programSectionEnrollmentId,
    retry: false,
  });
}

export function useMisInscripcionesAMesas() {
  return useQuery({ queryKey: ['me', 'exam-board-registrations'], queryFn: () => apiFetch('/me/exam-board-registrations') });
}

export function useMyExamFees() {
  return useQuery({ queryKey: ['me', 'exam-board-registrations', 'exam-fees'], queryFn: () => apiFetch('/me/exam-board-registrations/exam-fees') });
}

export function useInscribirmeAMesa() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ examBoardId, programSectionEnrollmentId }) =>
      apiFetch('/me/exam-board-registrations', { method: 'POST', body: JSON.stringify({ examBoardId, programSectionEnrollmentId }) }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['me', 'exam-board-registrations'] });
      queryClient.invalidateQueries({ queryKey: ['me', 'exam-boards'] });
    },
  });
}

export function useDarmeDeBajaDeMesa() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (registrationId) => apiFetch(`/me/exam-board-registrations/${registrationId}/withdraw`, { method: 'POST' }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['me', 'exam-board-registrations'] });
      queryClient.invalidateQueries({ queryKey: ['me', 'exam-boards'] });
    },
  });
}

export function useNotasDeMateria(sectionEnrollmentId) {
  return useQuery({
    queryKey: ['me', 'section-enrollments', sectionEnrollmentId, 'grade-items'],
    queryFn: () => apiFetch(`/me/section-enrollments/${sectionEnrollmentId}/grade-items`),
    enabled: !!sectionEnrollmentId,
  });
}

export function useEvaluationDatesOfSubject(sectionEnrollmentId) {
  return useQuery({
    queryKey: ['me', 'section-enrollments', sectionEnrollmentId, 'evaluation-dates'],
    queryFn: () => apiFetch(`/me/section-enrollments/${sectionEnrollmentId}/evaluation-dates`),
    enabled: !!sectionEnrollmentId,
  });
}

export function useGradeProjection(sectionEnrollmentId) {
  return useQuery({
    queryKey: ['me', 'section-enrollments', sectionEnrollmentId, 'grade-projection'],
    queryFn: () => apiFetch(`/me/section-enrollments/${sectionEnrollmentId}/grade-projection`),
    enabled: !!sectionEnrollmentId,
  });
}
