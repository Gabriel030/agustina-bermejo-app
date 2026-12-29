import { useQueries } from '@tanstack/react-query';
import { useEvaluationSchemes } from '@/features/evaluation';
import { usePrograms } from '@/features/academic-structure/hooks/usePrograms';
import { useSubjects } from '@/features/academic-structure/hooks/useSubjects';
import { programCohortsQueryOptions } from '@/features/academic-structure/hooks/useCohorts';
import { buildSubjectBankRows, summarizeCohorts } from '@/features/academic-structure/lib/subjectBank';

export function useSubjectBank() {
  const subjects = useSubjects();
  const programs = usePrograms();
  const schemes = useEvaluationSchemes();
  const programList = programs.data ?? [];
  const activePrograms = programList.filter((program) => program.status === 'ACTIVE');
  const subjectList = subjects.data ?? [];
  const activeSubjects = subjectList.filter((subject) => subject.status === 'ACTIVE');

  const cohorts = useQueries({ queries: activePrograms.map((program) => programCohortsQueryOptions(program.id)) });
  const cohortsByProgramId = Object.fromEntries(activePrograms.map((program, index) => [program.id, cohorts[index].data ?? []]));

  const rows = buildSubjectBankRows({ subjects: subjectList, schemes: schemes.data, programs: programList });
  const totalActiveSections = activeSubjects.reduce((total, subject) => total + (subject.activeSectionCount ?? 0), 0);

  return {
    rows,
    isLoading: subjects.isLoading,
    isError: subjects.isError,
    refetch: subjects.refetch,
    activeProgramsCount: activePrograms.length,
    activeSectionsCount: subjects.isLoading ? null : totalActiveSections,
    cohorts: summarizeCohorts(cohortsByProgramId),
    pendingCount: subjectList.filter((subject) => subject.status === 'PENDING_APPROVAL').length,
  };
}
