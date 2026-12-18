import { describe, expect, it } from 'vitest';
import { countExamBoardsByStatus, examBoardSegment, examBoardSubject, filterExamBoards } from './examBoardList';

const boards = [
  { id: 1, subjectName: 'Didáctica General', status: 'SCHEDULED' },
  { id: 2, subjectName: null, courseSubjectName: 'Curso de Oratoria', status: 'CLOSED' },
  { id: 3, subjectName: 'Pedagogía', status: 'CANCELED' },
  { id: 4, subjectName: 'Pedagogía Social', status: 'SCHEDULED' },
];

describe('examBoardList', () => {
  it('counts boards by status and keeps the total under ALL', () => {
    expect(countExamBoardsByStatus(boards)).toEqual({ ALL: 4, SCHEDULED: 2, CLOSED: 1, CANCELED: 1 });
  });

  it('falls back to the course subject name and then to a generic label', () => {
    expect(examBoardSubject(boards[1])).toBe('Curso de Oratoria');
    expect(examBoardSubject({ subjectName: null, courseSubjectName: null })).toBe('Materia');
  });

  it('filters by segment and by accent-insensitive subject search', () => {
    expect(filterExamBoards(boards, 'SCHEDULED', '').map((board) => board.id)).toEqual([1, 4]);
    expect(filterExamBoards(boards, 'ALL', 'pedagogia').map((board) => board.id)).toEqual([3, 4]);
    expect(filterExamBoards(boards, 'SCHEDULED', ' PEDAGOGIA ').map((board) => board.id)).toEqual([4]);
  });

  it('ignores an unknown segment value', () => {
    expect(examBoardSegment('NOPE')).toBe('ALL');
    expect(examBoardSegment('CLOSED')).toBe('CLOSED');
  });
});
