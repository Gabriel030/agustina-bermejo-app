import { describe, expect, it } from 'vitest';
import { boardsNeedingAttention } from './examBoardAttention';

const now = new Date(2026, 11, 17, 10, 0);

describe('boardsNeedingAttention', () => {
  it('flags past scheduled boards as ready to close and upcoming boards without tribunal', () => {
    const result = boardsNeedingAttention(
      [
        { id: 1, subjectName: 'Pasada', examDate: '2026-12-10', tribunal: [{ name: 'A' }] },
        { id: 2, subjectName: 'Sin tribunal', examDate: '2026-12-18', tribunal: [] },
        { id: 3, subjectName: 'Con tribunal', examDate: '2026-12-19', tribunal: [{ name: 'B' }] },
      ],
      now,
    );
    expect(result.map((item) => [item.id, item.kind])).toEqual([[1, 'close'], [2, 'noTribunal']]);
  });

  it('keeps the boards ordered by date and uses the course subject name when needed', () => {
    const result = boardsNeedingAttention(
      [
        { id: 5, courseSubjectName: 'Módulo', examDate: '2027-01-20', tribunalInstructorIds: [] },
        { id: 4, subjectName: 'Antes', examDate: '2026-12-01', tribunalInstructorIds: [3] },
      ],
      now,
    );
    expect(result.map((item) => item.title)).toEqual(['Antes', 'Módulo']);
  });

  it('is empty when nothing needs attention', () => {
    expect(boardsNeedingAttention([{ id: 1, subjectName: 'X', examDate: '2026-12-20', tribunal: [{ name: 'A' }] }], now)).toEqual([]);
  });
});
