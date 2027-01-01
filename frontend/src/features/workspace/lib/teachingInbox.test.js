import { describe, expect, it } from 'vitest';
import { buildTeachingRows } from './teachingInbox';

describe('course dates in the teaching inbox', () => {
  it('shows the course date range for courses and keeps the term label for programs', () => {
    const dates = { termStartDate: '2027-06-07T00:00:00', termEndDate: '2027-11-30T23:59:59', slots: [], subjectName: 'Materia', sectionName: 'A' };
    const rows = buildTeachingRows([], [{ ...dates, id: 1, type: 'COURSE' }, { ...dates, id: 2, type: 'PROGRAM' }], []);
    expect(rows.map((row) => row.period)).toEqual(['07/06 al 30/11/2027', '1er cuatr. 2027']);
  });
});
