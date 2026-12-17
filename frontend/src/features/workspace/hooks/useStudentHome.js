import { useMisInscripciones, useMisMatriculaciones, useMiProgreso } from '@/features/enrollment';
import { useMyFreeSectionEnrollmentIds } from '@/features/attendance';
import { describeRegularity, useMyRegularity } from '@/features/identity';
import { describeNotRegularNotice } from '@/features/workspace/lib/studentRegularityNotice';
import { activePrograms, activeSubjects, activeSubjectsCount, currentProgram, listedSubjects } from '@/features/workspace/lib/studentHome';

export function useStudentHome() {
  const enrollments = useMisMatriculaciones();
  const sectionEnrollments = useMisInscripciones();
  const program = currentProgram(enrollments.data);
  const graduated = program?.status === 'COMPLETED';
  const progress = useMiProgreso(program?.id);
  const regularity = useMyRegularity('PROGRAM', graduated ? null : program?.id);

  const hasAttendanceReason = regularity.data?.reasons?.includes('FREE_IN_ACTIVE_SECTION') === true;
  const inProgress = activeSubjects(sectionEnrollments.data);
  const freeIds = useMyFreeSectionEnrollmentIds(
    inProgress.map((enrollment) => enrollment.id),
    hasAttendanceReason,
  );
  const freeSubjectNames = inProgress.filter((enrollment) => freeIds.includes(enrollment.id)).map((enrollment) => enrollment.subjectName);

  return {
    enrollments,
    sectionEnrollments,
    program,
    hasSeveralPrograms: activePrograms(enrollments.data).length > 1,
    progress,
    regularityView: regularity.data?.institutionallyRegular ? describeRegularity(regularity.data) : null,
    notRegularNotice: describeNotRegularNotice(regularity.data, freeSubjectNames),
    activeCount: activeSubjectsCount(sectionEnrollments.data),
    subjects: listedSubjects(sectionEnrollments.data),
  };
}
