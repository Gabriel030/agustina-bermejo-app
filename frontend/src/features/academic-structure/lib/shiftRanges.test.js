import { describe, expect, it } from 'vitest';
import { activeSegments, buildShiftChangeRows, gapNotes, moduleCount, overlapSegments, toDraft, validateShiftDraft } from './shiftRanges';

const RANGES = [
  { shift: 'MORNING', startTime: '08:00:00', endTime: '12:00:00', active: true },
  { shift: 'AFTERNOON', startTime: '14:00:00', endTime: '18:00:00', active: true },
  { shift: 'EVENING', startTime: '18:30:00', endTime: '22:00:00', active: true },
];

describe('shiftRanges', () => {
  it('trimsSecondsWhenBuildingTheDraft', () => {
    expect(toDraft(RANGES).MORNING).toEqual({ active: true, startTime: '08:00', endTime: '12:00' });
  });

  it('acceptsAValidDraft', () => {
    expect(validateShiftDraft(toDraft(RANGES))).toEqual({});
  });

  it('rejectsEndBeforeStart', () => {
    const draft = toDraft(RANGES);
    draft.MORNING.endTime = '07:00';
    expect(validateShiftDraft(draft).MORNING).toMatch(/posterior/);
  });

  it('flagsOverlapOnBothShifts', () => {
    const draft = toDraft(RANGES);
    draft.AFTERNOON.startTime = '11:00';
    const errors = validateShiftDraft(draft);
    expect(errors.MORNING).toMatch(/superpone/);
    expect(errors.AFTERNOON).toMatch(/superpone/);
  });

  it('ignoresInactiveShiftsWhenCheckingOverlap', () => {
    const draft = toDraft(RANGES);
    draft.AFTERNOON.startTime = '11:00';
    draft.AFTERNOON.active = false;
    expect(validateShiftDraft(draft)).toEqual({});
  });

  it('requiresAtLeastOneActiveShift', () => {
    const draft = toDraft(RANGES);
    Object.values(draft).forEach((range) => {
      range.active = false;
    });
    expect(validateShiftDraft(draft).general).toBeDefined();
  });

  it('listsOnlyChangedFields', () => {
    const draft = toDraft(RANGES);
    draft.EVENING.active = false;
    draft.MORNING.endTime = '12:30';
    const rows = buildShiftChangeRows(toDraft(RANGES), draft);
    expect(rows.map((row) => row.key)).toEqual(['MORNING-endTime', 'EVENING-active']);
  });

  it('countsFortyMinuteModules', () => {
    expect(moduleCount({ startTime: '08:00', endTime: '12:00' })).toBe(6);
  });

  it('describesGapsBetweenShifts', () => {
    expect(gapNotes(activeSegments(toDraft(RANGES)))[0]).toMatch(/2 h sin turno entre mañana y tarde/);
  });

  it('detectsOverlappingSegments', () => {
    const draft = toDraft(RANGES);
    draft.AFTERNOON.startTime = '11:00';
    expect(overlapSegments(activeSegments(draft))).toEqual([{ start: 660, end: 720 }]);
  });
});
