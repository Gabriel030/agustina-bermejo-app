import { describe, expect, it } from 'vitest';
import { courseworkExamples, effectiveYearOptions, finalExample, gradeRoundingChangeRows, gradeRoundingPayload, hasGradeRoundingChanges } from './gradeRounding';

const inForce = { year: 2026, source: 'DEFAULT', courseworkMode: 'NONE', finalMode: 'NONE', finalDecimals: 2 };
const draftOf = (changes = {}) => ({ courseworkMode: 'NONE', finalMode: 'NONE', finalDecimals: 2, effectiveFromYear: 2026, ...changes });

describe('gradeRounding', () => {
  it('given each coursework mode, then the examples show how 6,40 and 6,75 are stored', () => {
    expect(courseworkExamples('NONE')).toEqual([{ entered: '6,40', stored: '6,40' }, { entered: '6,75', stored: '6,75' }]);
    expect(courseworkExamples('HALF_POINT')).toEqual([{ entered: '6,40', stored: '6,5' }, { entered: '6,75', stored: '7,0' }]);
    expect(courseworkExamples('NEAREST_INTEGER')).toEqual([{ entered: '6,40', stored: '6' }, { entered: '6,75', stored: '7' }]);
    expect(courseworkExamples('UP_TO_INTEGER')).toEqual([{ entered: '6,40', stored: '7' }, { entered: '6,75', stored: '7' }]);
  });

  it('given an unrounded final, then the decimals decide how 7,25 is stored', () => {
    expect(finalExample('NONE', 1).stored).toBe('7,3');
    expect(finalExample('NONE', 0).stored).toBe('7');
    expect(finalExample('NONE', 2).stored).toBe('7,25');
  });

  it('given the year in force, then it offers that year and the next two', () => {
    expect(effectiveYearOptions(inForce)).toEqual([2026, 2027, 2028]);
  });

  it('given decimals changed with a rounding final mode, then it is not a change', () => {
    const rounded = { ...inForce, finalMode: 'NEAREST_INTEGER' };
    expect(hasGradeRoundingChanges(rounded, draftOf({ finalMode: 'NEAREST_INTEGER', finalDecimals: 0 }))).toBe(false);
    expect(hasGradeRoundingChanges(inForce, draftOf({ finalDecimals: 1 }))).toBe(true);
  });

  it('given a changed coursework mode, then the rows are the coursework change and the year', () => {
    const rows = gradeRoundingChangeRows(inForce, draftOf({ courseworkMode: 'NEAREST_INTEGER', effectiveFromYear: 2027 }));
    expect(rows.map((row) => row.key)).toEqual(['courseworkMode', 'effectiveFromYear']);
    expect(rows[0]).toMatchObject({ today: 'Sin redondeo, 2 decimales', next: 'Al entero más cercano', difference: '6,40 se guarda como 6' });
    expect(rows[1].next).toBe('Ciclo lectivo 2027');
  });

  it('given a rounding final mode, then the payload keeps the decimals in force', () => {
    expect(gradeRoundingPayload(draftOf({ finalMode: 'UP_TO_INTEGER', finalDecimals: 0 }), inForce)).toEqual({ courseworkMode: 'NONE', finalMode: 'UP_TO_INTEGER', finalDecimals: 2 });
  });
});
