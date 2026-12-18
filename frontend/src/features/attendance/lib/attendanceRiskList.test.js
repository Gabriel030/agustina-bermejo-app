import { describe, expect, it } from 'vitest';
import {
  attendanceRiskAbsenceSummary,
  attendanceRiskListQuery,
  attendanceRiskStudentLabel,
  formatAbsencePercent,
  formatDocumentNumber,
  readAttendanceRiskFilters,
} from './attendanceRiskList';

describe('attendanceRiskList', () => {
  it('readsNoStatusWhenTheUrlHasNone', () => {
    expect(readAttendanceRiskFilters(new URLSearchParams())).toEqual({ status: null });
  });

  it('ignoresAnUnknownStatus', () => {
    expect(readAttendanceRiskFilters(new URLSearchParams('status=ANY'))).toEqual({ status: null });
  });

  it('readsTheStatusFromTheUrl', () => {
    expect(readAttendanceRiskFilters(new URLSearchParams('status=NEAR_LIMIT&termId=5'))).toEqual({ status: 'NEAR_LIMIT' });
  });

  it('asksForTheMaximumPageSizeWithZeroBasedPages', () => {
    const query = new URLSearchParams(attendanceRiskListQuery({ status: 'FREE', page: 2 }));
    expect(query.get('page')).toBe('2');
    expect(query.get('size')).toBe('100');
    expect(query.get('status')).toBe('FREE');
  });

  it('leavesTheStatusOutWhenNoChipIsPressed', () => {
    expect(new URLSearchParams(attendanceRiskListQuery({ status: null, page: 0 })).has('status')).toBe(false);
  });

  it('writesTheStudentAsLastNameCommaFirstName', () => {
    expect(attendanceRiskStudentLabel({ firstName: 'Lucía', lastName: 'Gómez' })).toBe('Gómez, Lucía');
  });

  it('summarizesTheAbsencesWithClassesPercentAndMaximum', () => {
    expect(attendanceRiskAbsenceSummary({ countableAbsences: 5, classesHeld: 12, absencePercent: 41.7, maxAbsencePercent: 25 })).toBe(
      '5 de 12 clases · 42 % · máx. 25 %',
    );
  });

  it('showsAbsencePercentagesWithoutDecimals', () => {
    expect(formatAbsencePercent(28)).toBe('28 %');
    expect(formatAbsencePercent(27.6)).toBe('28 %');
    expect(formatAbsencePercent(37.5)).toBe('38 %');
  });

  it('groupsDocumentNumbersByThousands', () => {
    expect(formatDocumentNumber('40111222')).toBe('40.111.222');
  });
});
