import { describe, expect, it } from 'vitest';
import { describeNotRegularNotice } from '@/features/workspace/lib/studentRegularityNotice';

const ATTENDANCE_LINK = '/alumno/mis-carreras?tab=asistencia';

describe('describeNotRegularNotice', () => {
  it('returnsNothingWhenTheStudentIsRegular', () => {
    expect(describeNotRegularNotice({ institutionallyRegular: true, reasons: [] }, ['Álgebra'])).toBeNull();
  });

  it('returnsNothingWhileRegularityIsUnknown', () => {
    expect(describeNotRegularNotice(undefined, [])).toBeNull();
  });

  it('namesTheSubjectAndLinksToAttendanceWhenFreeBecauseOfAbsences', () => {
    const notice = describeNotRegularNotice({ institutionallyRegular: false, reasons: ['FREE_IN_ACTIVE_SECTION'] }, ['Álgebra']);
    expect(notice).toEqual({ message: 'No sos alumno regular en Álgebra.', attendanceTo: ATTENDANCE_LINK });
  });

  it('joinsSeveralSubjectsWithCommasAndY', () => {
    const notice = describeNotRegularNotice({ institutionallyRegular: false, reasons: ['FREE_IN_ACTIVE_SECTION'] }, ['Álgebra', 'Física', 'Química']);
    expect(notice.message).toBe('No sos alumno regular en Álgebra, Física y Química.');
  });

  it('keepsTheLinkButOmitsTheSubjectWhileItIsStillUnknown', () => {
    const notice = describeNotRegularNotice({ institutionallyRegular: false, reasons: ['FREE_IN_ACTIVE_SECTION'] }, []);
    expect(notice).toEqual({ message: 'No sos alumno regular.', attendanceTo: ATTENDANCE_LINK });
  });

  it('offersNoAttendanceLinkWhenTheReasonIsNotAbsences', () => {
    const notice = describeNotRegularNotice({ institutionallyRegular: false, reasons: ['NO_ACTIVE_SECTION'] }, ['Álgebra']);
    expect(notice).toEqual({ message: 'No sos alumno regular.', attendanceTo: null });
  });
});
