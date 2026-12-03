import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { useSubjects, useTerminos } from '@/features/academic-structure';
import { termOptionLabel } from '../lib/examBoardForm';
import { useInstructores } from './useMesasDeExamen';

export function useCreateExamBoard() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload) => apiFetch('/exam-boards', { method: 'POST', body: JSON.stringify(payload) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['exam-boards'] }),
  });
}

function useCourseSubjectOptions({ enabled }) {
  const courses = useQuery({ queryKey: ['courses', 'ACTIVE'], queryFn: () => apiFetch('/courses?status=ACTIVE'), enabled });
  const courseList = courses.data ?? [];
  const subjectQueries = useQueries({
    queries: courseList.map((course) => ({
      queryKey: ['courses', course.id, 'subjects', 'ACTIVE'],
      queryFn: () => apiFetch(`/courses/${course.id}/subjects?status=ACTIVE`),
      enabled,
    })),
  });
  const options = courseList.flatMap((course, index) =>
    (subjectQueries[index]?.data ?? []).map((subject) => ({ value: subject.id, label: `${course.name} · ${subject.name}` })),
  );
  const failed = courses.isError ? courses : subjectQueries.find((query) => query.isError);
  return {
    options,
    isLoading: enabled && (courses.isLoading || subjectQueries.some((query) => query.isLoading)),
    error: failed?.error ?? null,
    isError: Boolean(failed),
    refetch: () => {
      if (courses.isError) courses.refetch();
      subjectQueries.forEach((query) => query.isError && query.refetch());
    },
  };
}

export function useExamBoardFormOptions({ needsCourseSubjects }) {
  const subjects = useSubjects('ACTIVE');
  const terms = useTerminos();
  const instructors = useInstructores();
  const courseSubjects = useCourseSubjectOptions({ enabled: needsCourseSubjects });

  const base = [subjects, terms, instructors];
  const failed = base.find((query) => query.isError) ?? (courseSubjects.isError ? courseSubjects : null);

  return {
    subjectOptions: (subjects.data ?? []).map((subject) => ({ value: subject.id, label: subject.name })),
    termOptions: (terms.data ?? []).map((term) => ({ value: term.id, label: termOptionLabel(term) })),
    instructorOptions: (instructors.data ?? []).map((instructor) => ({ value: instructor.id, label: instructor.name })),
    courseSubjectOptions: courseSubjects.options,
    isLoading: base.some((query) => query.isLoading) || courseSubjects.isLoading,
    isError: Boolean(failed),
    error: failed?.error ?? null,
    refetch: () => {
      base.forEach((query) => query.isError && query.refetch());
      if (courseSubjects.isError) courseSubjects.refetch();
    },
  };
}
