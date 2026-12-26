import { useQuery, useQueries } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { syllabusCandidates } from '@/features/academic-structure/lib/syllabus';
import { useCourses } from './useCourses';

function subjectSource(subject) {
  return { id: subject.id, name: subject.name, syllabus: subject.syllabus, context: (subject.programNames ?? []).join(', ') };
}

function moduleSourcesOf(course, moduleQuery) {
  return (moduleQuery?.data ?? []).map((courseSubject) => ({
    id: courseSubject.id,
    name: courseSubject.name,
    syllabus: courseSubject.syllabus,
    context: course.name,
  }));
}

export function useSyllabusSourceCandidates(owner) {
  const isSubject = owner.kind === 'subject';
  const subjectsQuery = useQuery({
    queryKey: ['subjects', { status: undefined }],
    queryFn: () => apiFetch('/subjects'),
    enabled: isSubject,
  });
  const coursesQuery = useCourses(undefined, { enabled: !isSubject });
  const courses = coursesQuery.data ?? [];
  const moduleQueries = useQueries({
    queries: courses.map((course) => ({
      queryKey: ['course-subjects', course.id],
      queryFn: () => apiFetch(`/courses/${course.id}/subjects`),
      enabled: !isSubject,
    })),
  });

  const sources = isSubject
    ? (subjectsQuery.data ?? []).map(subjectSource)
    : courses.flatMap((course, index) => moduleSourcesOf(course, moduleQueries[index]));

  const isLoading = isSubject
    ? subjectsQuery.isLoading
    : coursesQuery.isLoading || moduleQueries.some((moduleQuery) => moduleQuery.isLoading);
  const isError = isSubject
    ? subjectsQuery.isError
    : coursesQuery.isError || moduleQueries.some((moduleQuery) => moduleQuery.isError);

  return {
    candidates: syllabusCandidates(owner, sources),
    isLoading,
    isError,
    refetch: () => (isSubject ? subjectsQuery.refetch() : coursesQuery.refetch()),
  };
}
