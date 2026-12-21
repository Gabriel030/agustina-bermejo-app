import { describe, expect, it } from 'vitest';
import {
  canRecordTeacherAttendance,
  isTeacherAttendanceReady,
  teacherAttendanceRequest,
  teachersToRecord,
} from '@/features/attendance/lib/teacherAttendance';

const both = new Set(['attendance.read_teacher', 'attendance.record_teacher']);

describe('teacherAttendance', () => {
  it('givenRecordPermission_whenRoleIsPreceptorOrSubdirector_thenCanRecord', () => {
    expect(canRecordTeacherAttendance(both, 'preceptor')).toBe(true);
    expect(canRecordTeacherAttendance(both, 'subdirector')).toBe(true);
    expect(canRecordTeacherAttendance(both, 'director')).toBe(false);
    expect(canRecordTeacherAttendance(new Set(['attendance.read_teacher']), 'preceptor')).toBe(false);
    expect(canRecordTeacherAttendance(null, 'preceptor')).toBe(false);
  });

  it('givenStatusNeedingDetail_whenDetailMissing_thenIsNotReady', () => {
    expect(isTeacherAttendanceReady({ status: '', arrivalTime: '', reason: '' })).toBe(false);
    expect(isTeacherAttendanceReady({ status: 'ABSENT', arrivalTime: '', reason: '' })).toBe(true);
    expect(isTeacherAttendanceReady({ status: 'LATE', arrivalTime: '', reason: '' })).toBe(false);
    expect(isTeacherAttendanceReady({ status: 'LATE', arrivalTime: '19:10', reason: '' })).toBe(true);
    expect(isTeacherAttendanceReady({ status: 'JUSTIFIED', arrivalTime: '', reason: '   ' })).toBe(false);
  });

  it('givenAStatus_whenBuildingTheRequest_thenSendsOnlyTheDetailThatApplies', () => {
    expect(teacherAttendanceRequest({ status: 'PRESENT', arrivalTime: '19:10', reason: 'x' })).toEqual({ status: 'PRESENT', arrivalTime: '', justificationReason: '' });
    expect(teacherAttendanceRequest({ status: 'JUSTIFIED', arrivalTime: '19:10', reason: ' Paro ' })).toEqual({ status: 'JUSTIFIED', arrivalTime: '', justificationReason: 'Paro' });
  });

  it('givenRecordsAndAssignments_whenListingTeachers_thenKeepsRecordedAndAddsOnlyThoseTeachingThatDay', () => {
    const instructors = [
      { instructorId: 7, instructorNombre: 'Paula Ríos', startAt: '2026-03-01T00:00:00', endAt: '2026-12-31T00:00:00' },
      { instructorId: 8, instructorNombre: 'Juan Paz', startAt: '2026-03-01T00:00:00', endAt: '2026-12-31T00:00:00' },
      { instructorId: 9, instructorNombre: 'Ana Gil', startAt: '2026-03-01T00:00:00', endAt: '2026-06-30T00:00:00' },
    ];
    const records = [{ instructorId: 7, instructorName: 'Paula Ríos', status: 'PRESENT' }];
    const teachers = teachersToRecord(instructors, records, '2026-12-14');
    expect(teachers.map((teacher) => [teacher.instructorId, teacher.record?.status ?? null])).toEqual([[7, 'PRESENT'], [8, null]]);
  });
});
