import { describe, expect, it, vi } from 'vitest';
import {
  buildGradePayload,
  columnLoadSummary,
  isColumnLocked,
  isColumnPublishable,
  pruneLockedDrafts,
  collectPendingJobs,
  correctionOf,
  findSavedCell,
  formatScore,
  hasInvalidDraft,
  isValidScore,
  parseScore,
  pendingRequirementsText,
  GRID_CONDITION,
  patchDraft,
  scoreTextState,
  settleDraft,
  summarizeSave,
} from './gradeGrid';

const exam1 = { type: 'EXAM', sequenceNumber: 1, date: '2026-09-15' };
const final = { type: 'FINAL', sequenceNumber: 1, date: null };
const saved = { gradeItemId: 5, type: 'EXAM', sequenceNumber: 1, score: 7, date: '2026-09-15T10:00:00', comments: 'ok' };
const now = new Date(2026, 10, 2, 9, 5, 7);

describe('score parsing', () => {
  it('accepts a decimal comma and rejects out of range or more than two decimals', () => {
    expect(parseScore('7,5')).toBe(7.5);
    expect(scoreTextState('7,5')).toBe('valid');
    expect(scoreTextState('')).toBe('empty');
    expect(scoreTextState('0,5')).toBe('invalid');
    expect(scoreTextState('10,5')).toBe('invalid');
    expect(scoreTextState('7,555')).toBe('invalid');
    expect(scoreTextState('abc')).toBe('invalid');
    expect(isValidScore(10)).toBe(true);
    expect(isValidScore(1)).toBe(true);
  });

  it('formats with a decimal comma', () => {
    expect(formatScore(8.5)).toBe('8,5');
    expect(formatScore(null)).toBe('');
  });
});

describe('drafts', () => {
  it('drops the draft when the text goes back to the saved value', () => {
    const edited = patchDraft({}, 'k', saved, { score: '8' });
    expect(edited.k.score).toBe('8');
    expect(patchDraft(edited, 'k', saved, { score: '7' })).toEqual({});
  });

  it('keeps an empty draft while typing and drops it on settle', () => {
    const cleared = patchDraft({}, 'k', saved, { score: '' });
    expect(cleared.k.score).toBe('');
    expect(settleDraft(cleared, 'k')).toEqual({});
    expect(settleDraft({ k: { score: '3', comments: '', date: '' } }, 'k').k.score).toBe('3');
  });

  it('shows previous to new only for a valid different score over a saved one', () => {
    expect(correctionOf({ score: '8' }, saved)).toEqual({ previous: 7, next: 8 });
    expect(correctionOf({ score: '7' }, saved)).toBeNull();
    expect(correctionOf({ score: '11' }, saved)).toBeNull();
    expect(correctionOf({ score: '8' }, undefined)).toBeNull();
  });

  it('flags invalid drafts', () => {
    expect(hasInvalidDraft({ a: { score: '11' } })).toBe(true);
    expect(hasInvalidDraft({ a: { score: '9' }, b: { score: '' } })).toBe(false);
  });
});

describe('payload', () => {
  it('reuses the saved date and trims comments for a correction', () => {
    const payload = buildGradePayload({ column: exam1, draft: { score: '8,5', comments: ' bien ', date: '2026-09-15' }, saved, now });
    expect(payload).toEqual({ type: 'EXAM', sequenceNumber: 1, score: 8.5, date: '2026-09-15T10:00:00', comments: 'bien' });
  });

  it('uses the current local date time for a new grade and null for blank comments', () => {
    const payload = buildGradePayload({ column: final, draft: { score: '9', comments: '', date: '' }, saved: undefined, now });
    expect(payload).toEqual({ type: 'FINAL', sequenceNumber: 1, score: 9, date: '2026-11-02T09:05:07', comments: null });
  });

  it('uses the chosen day when it differs from the saved one', () => {
    const payload = buildGradePayload({ column: exam1, draft: { score: '7', comments: 'ok', date: '2026-10-01' }, saved, now });
    expect(payload.date).toBe('2026-10-01T12:00:00');
  });
});

describe('pending jobs', () => {
  const students = [
    { enrollmentId: 1, grades: [saved] },
    { enrollmentId: 2, grades: [] },
  ];
  const draft = (score) => ({ score, comments: '', date: '' });

  it('collects only valid drafts that are not already saving', () => {
    const drafts = { '1:EXAM-1': draft('8'), '2:EXAM-1': draft('11') };
    expect(collectPendingJobs({ students, columns: [exam1], drafts, statuses: {}, now }).map((job) => job.enrollmentId)).toEqual([1]);
    expect(collectPendingJobs({ students, columns: [exam1], drafts, statuses: { '1:EXAM-1': 'saving' }, now })).toEqual([]);
  });
});

describe('summary', () => {
  it('pluralizes and reports failures', () => {
    expect(summarizeSave(1, 0)).toBe('1 nota guardada');
    expect(summarizeSave(3, 0)).toBe('3 notas guardadas');
    expect(summarizeSave(2, 1)).toBe('2 guardadas, 1 con error');
  });
});

describe('publication helpers', () => {
  const exam = { type: 'EXAM', sequenceNumber: 1, published: true };
  const tp = { type: 'TP', sequenceNumber: 1, published: false };
  const final = { type: 'FINAL', sequenceNumber: 1, published: true };

  it('locks only published non final columns', () => {
    expect(isColumnLocked(exam)).toBe(true);
    expect(isColumnLocked(tp)).toBe(false);
    expect(isColumnLocked(final)).toBe(false);
    expect(isColumnPublishable(tp)).toBe(true);
    expect(isColumnPublishable(final)).toBe(false);
  });

  it('drops drafts of locked columns and keeps the rest', () => {
    const drafts = { '1:EXAM-1': { score: '5' }, '1:TP-1': { score: '6' } };
    expect(pruneLockedDrafts(drafts, [exam, tp])).toEqual({ '1:TP-1': { score: '6' } });
  });

  it('counts loaded and missing grades per column', () => {
    const students = [{ grades: [{ type: 'TP', sequenceNumber: 1, score: 6 }] }, { grades: [] }];
    expect(columnLoadSummary(students, tp)).toEqual({ loaded: 1, missing: 1, total: 2 });
  });
});

describe('findSavedCell equivalence with the linear lookup', () => {
  const legacyFindSavedCell = (student, column) =>
    student.grades.find((grade) => grade.type === column.type && grade.sequenceNumber === column.sequenceNumber);

  const withDuplicates = {
    grades: [
      { gradeItemId: 1, type: 'EXAM', sequenceNumber: 1, score: 4 },
      { gradeItemId: 2, type: 'EXAM', sequenceNumber: 1, score: 9 },
      { gradeItemId: 3, type: 'EXAM', sequenceNumber: 2, score: 6 },
      { gradeItemId: 4, type: 'FINAL', sequenceNumber: 1, score: 8 },
    ],
  };
  const withoutGrades = { grades: [] };
  const columns = [
    { type: 'EXAM', sequenceNumber: 1 },
    { type: 'EXAM', sequenceNumber: 2 },
    { type: 'EXAM', sequenceNumber: 3 },
    { type: 'FINAL', sequenceNumber: 1 },
    { type: 'FINAL', sequenceNumber: 2 },
    { type: 'MAKEUP', sequenceNumber: 1 },
  ];

  it('returns exactly what the linear lookup returned for every cell', () => {
    for (const student of [withDuplicates, withoutGrades]) {
      for (const column of columns) {
        expect(findSavedCell(student, column)).toBe(legacyFindSavedCell(student, column));
      }
    }
  });

  it('keeps the first grade when a cell is duplicated and returns undefined when missing', () => {
    expect(findSavedCell(withDuplicates, columns[0]).gradeItemId).toBe(1);
    expect(findSavedCell(withDuplicates, columns[2])).toBeUndefined();
    expect(findSavedCell(withoutGrades, columns[0])).toBeUndefined();
  });

  it('builds the index once per student and not once per cell', () => {
    const iterations = vi.fn();
    const grades = new Proxy(
      [{ type: 'EXAM', sequenceNumber: 1, score: 5 }],
      { get: (target, property, receiver) => { if (property === Symbol.iterator) iterations(); return Reflect.get(target, property, receiver); } },
    );
    const student = { grades };
    columns.forEach((column) => findSavedCell(student, column));
    expect(iterations).toHaveBeenCalledTimes(1);
  });
});

describe('approval pending condition', () => {
  it('has its own badge', () => {
    expect(GRID_CONDITION.APPROVAL_PENDING).toEqual({ label: 'Promocionada · falta aprobar', tone: 'warning' });
  });

  it('lists the missing subjects after falta', () => {
    expect(pendingRequirementsText(['Didáctica', 'Lingüística'])).toBe('falta: Didáctica, Lingüística');
  });

  it('is empty without missing subjects', () => {
    expect(pendingRequirementsText([])).toBe('');
    expect(pendingRequirementsText(undefined)).toBe('');
  });
});
