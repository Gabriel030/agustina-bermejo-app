import { useQueries } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { useEvaluationSchemes } from '@/features/evaluation';
import { usePrograms } from '@/features/academic-structure/hooks/usePrograms';
import { useSubjects } from '@/features/academic-structure/hooks/useSubjects';
import { programCohortsQueryOptions } from '@/features/academic-structure/hooks/useCohorts';
import { buildSubjectBankRows, summarizeCohorts } from '@/features/academic-structure/lib/subjectBank';

function programSubjectsQuery(programId) {
  return {
    queryKey: ['program-subjects', { programId, status: undefined }],
    queryFn: () => apiFetch(`/programs/${programId}/subjects`),
  };
}

function activeSectionsQuery(subjectId) {
  return {
    queryKey: ['subject-active-sections', subjectId],
    queryFn: () => apiFetch(`/subjects/${subjectId}/sections?status=ACTIVE`),
  };
}

export function useSubjectBank() {
  const subjects = useSubjects();
  const programs = usePrograms();
  const schemes = useEvaluationSchemes();
  const programList = programs.data ?? [];
  const activePrograms = programList.filter((program) => program.status === 'ACTIVE');
  const subjectList = subjects.data ?? [];
  const activeSubjects = subjectList.filter((subject) => subject.status === 'ACTIVE');

  const programSubjects = useQueries({ queries: programList.map((program) => programSubjectsQuery(program.id)) });
  const cohorts = useQueries({ queries: activePrograms.map((program) => programCohortsQueryOptions(program.id)) });
  const sections = useQueries({ queries: activeSubjects.map((subject) => activeSectionsQuery(subject.id)) });

  const programSubjectsByProgramId = Object.fromEntries(programList.map((program, index) => [program.id, programSubjects[index].data]));
  const cohortsByProgramId = Object.fromEntries(activePrograms.map((program, index) => [program.id, cohorts[index].data ?? []]));
  const activeSectionCounts = Object.fromEntries(
    activeSubjects.map((subject, index) => [subject.id, sections[index].data ? sections[index].data.length : null]),
  );

  const rows = buildSubjectBankRows({
    subjects: subjectList,
    programs: programList,
    programSubjectsByProgramId,
    activeSectionCounts,
    schemes: schemes.data,
  });
  const sectionsReady = sections.every((query) => !query.isLoading);
  const totalActiveSections = sections.reduce((total, query) => total + (query.data?.length ?? 0), 0);

  return {
    rows,
    isLoading: subjects.isLoading,
    isError: subjects.isError,
    refetch: subjects.refetch,
    activeProgramsCount: activePrograms.length,
    activeSectionsCount: sectionsReady ? totalActiveSections : null,
    cohorts: summarizeCohorts(cohortsByProgramId),
    pendingCount: subjectList.filter((subject) => subject.status === 'PENDING_APPROVAL').length,
  };
}
