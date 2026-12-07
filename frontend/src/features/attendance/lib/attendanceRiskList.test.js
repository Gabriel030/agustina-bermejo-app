import { describe, expect, it } from 'vitest';
import {
  attendanceRiskListQuery,
  formatAbsencePercent,
  formatDocumentNumber,
  readAttendanceRiskFilters,
} from './attendanceRiskList';

describe('attendanceRiskList', () => {
  it('readsEmptyFiltersAsTheFirstUnfilteredPage', () => {
    expect(readAttendanceRiskFilters(new URLSearchParams())).toEqual({ programId: '', termId: '', status: null, page: 1 });
  });

  it('ignoresAnUnknownStatusAndAnInvalidPage', () => {
    expect(readAttendanceRiskFilters(new URLSearchParams('status=ANY&page=-3'))).toMatchObject({ status: null, page: 1 });
  });

  it('readsTheStatusAndThePageFromTheUrl', () => {
    expect(readAttendanceRiskFilters(new URLSearchParams('status=NEAR_LIMIT&page=3&termId=5'))).toMatchObject({
      status: 'NEAR_LIMIT',
      page: 3,
      termId: '5',
    });
  });

  it('sendsZeroBasedPagesWithTheServerPageSize', () => {
    const query = new URLSearchParams(attendanceRiskListQuery({ programId: '7', termId: '', status: 'FREE', page: 3 }));
    expect(query.get('page')).toBe('2');
    expect(query.get('size')).toBe('20');
    expect(query.get('status')).toBe('FREE');
    expect(query.get('programId')).toBe('7');
    expect(query.has('termId')).toBe(false);
  });

  it('leavesTheStatusOutWhenNoChipIsPressed', () => {
    expect(new URLSearchParams(attendanceRiskListQuery({ status: null, page: 1 })).has('status')).toBe(false);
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
