import { useMyFreeSectionEnrollmentIds } from '@/features/attendance';
import { describeNotRegularNotice } from '@/features/workspace/lib/studentRegularityNotice';
import { activeSubjects } from '@/features/workspace/lib/studentHome';

const ATTENDANCE_REASON = 'FREE_IN_ACTIVE_SECTION';

export function useNotRegularNotice(regularity, sectionEnrollments) {
  const hasAttendanceReason = regularity?.reasons?.includes(ATTENDANCE_REASON) === true;
  const inProgress = activeSubjects(sectionEnrollments);
  const freeIds = useMyFreeSectionEnrollmentIds(
    inProgress.map((enrollment) => enrollment.id),
    hasAttendanceReason,
  );
  const freeSubjectNames = inProgress.filter((enrollment) => freeIds.includes(enrollment.id)).map((enrollment) => enrollment.subjectName);
  return describeNotRegularNotice(regularity, freeSubjectNames);
}
