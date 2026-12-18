import { useMisInscripciones, useMisMatriculaciones, useMiProgreso } from '@/features/enrollment';
import { describeRegularity, useMyRegularity } from '@/features/identity';
import { useNotRegularNotice } from '@/features/workspace/hooks/useNotRegularNotice';
import { activePrograms, activeSubjectsCount, currentProgram, listedSubjects } from '@/features/workspace/lib/studentHome';

export function useStudentHome() {
  const enrollments = useMisMatriculaciones();
  const sectionEnrollments = useMisInscripciones();
  const program = currentProgram(enrollments.data);
  const graduated = program?.status === 'COMPLETED';
  const progress = useMiProgreso(program?.id);
  const regularity = useMyRegularity('PROGRAM', graduated ? null : program?.id);

  const notRegularNotice = useNotRegularNotice(regularity.data, sectionEnrollments.data);

  return {
    enrollments,
    sectionEnrollments,
    program,
    hasSeveralPrograms: activePrograms(enrollments.data).length > 1,
    progress,
    regularityView: regularity.data?.institutionallyRegular ? describeRegularity(regularity.data) : null,
    notRegularNotice,
    activeCount: activeSubjectsCount(sectionEnrollments.data),
    subjects: listedSubjects(sectionEnrollments.data),
  };
}
