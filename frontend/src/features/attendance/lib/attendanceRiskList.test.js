import { describe, expect, it } from 'vitest';
import {
  attendanceRiskAbsenceSummary,
  attendanceRiskColumnOfSort,
  attendanceRiskListQuery,
  attendanceRiskStudentLabel,
  formatAbsencePercent,
  formatDocumentNumber,
  readAttendanceRiskFilters,
  writeAttendanceRiskFilters,
} from './attendanceRiskList';

describe('attendanceRiskList', () => {
  const empty = { status: null, q: '', programId: '', sort: null, descending: false, page: 1 };

  it('readsNoFiltersWhenTheUrlHasNone', () => {
    expect(readAttendanceRiskFilters(new URLSearchParams())).toEqual(empty);
  });

  it('ignoresAnUnknownStatusAndAnUnknownSort', () => {
    expect(readAttendanceRiskFilters(new URLSearchParams('status=ANY&sort=NOPE&page=-3'))).toEqual(empty);
  });

  it('readsEveryFilterFromTheUrl', () => {
    expect(readAttendanceRiskFilters(new URLSearchParams('status=NEAR_LIMIT&q=ana&programId=7&sort=ABSENCES&descending=true&page=3'))).toEqual({
      status: 'NEAR_LIMIT',
      q: 'ana',
      programId: '7',
      sort: 'ABSENCES',
      descending: true,
      page: 3,
    });
  });

  it('writesOnlyTheFiltersThatAreSet', () => {
    expect(writeAttendanceRiskFilters(empty).toString()).toBe('');
    expect(writeAttendanceRiskFilters({ ...empty, status: 'FREE', sort: 'STATUS', descending: true, page: 2 }).toString()).toBe(
      'status=FREE&sort=STATUS&descending=true&page=2',
    );
  });

  it('asksForOnePageOfTenWithZeroBasedPages', () => {
    const query = new URLSearchParams(attendanceRiskListQuery({ status: 'FREE', page: 3 }));
    expect(query.get('page')).toBe('2');
    expect(query.get('size')).toBe('10');
    expect(query.get('status')).toBe('FREE');
  });

  it('sendsTheSearchTheProgramAndTheSortOnlyWhenSet', () => {
    expect(attendanceRiskListQuery({ page: 1 })).toBe('page=0&size=10');
    expect(attendanceRiskListQuery({ q: 'ana', programId: '7', sort: 'PROGRAM', descending: true, page: 1 })).toBe(
      'q=ana&programId=7&sort=PROGRAM&descending=true&page=0&size=10',
    );
  });

  it('mapsEachSortableColumnToItsBackendSortAndBack', () => {
    expect(attendanceRiskColumnOfSort('LAST_CLASS')).toBe('lastClass');
    expect(attendanceRiskColumnOfSort('NOPE')).toBeNull();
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
