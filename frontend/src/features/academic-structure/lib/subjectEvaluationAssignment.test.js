import { describe, expect, it } from 'vitest';
import {
  assignmentItemsOf,
  blockReasonOf,
  changeTextOf,
  gradesSummaryOf,
  parseSelectedSubjectIds,
  serializeSelectedSubjectIds,
  splitAssignmentItems,
  toggleSubjectIds,
} from './subjectEvaluationAssignment';
import { assignmentItemFixture, evaluationSchemeFixture } from '@/test/fixtures/subjectEvaluationAssignment';

describe('subjectEvaluationAssignment', () => {
  it('keeps the unique positive subject ids of the query string in their order', () => {
    expect(parseSelectedSubjectIds('3,1,x,3,-2,0')).toEqual([3, 1]);
  });

  it('returns no ids when the query string has no selection', () => {
    expect(parseSelectedSubjectIds(null)).toEqual([]);
  });

  it('serializes the selection back into the query string format', () => {
    expect(serializeSelectedSubjectIds([4, 9])).toBe('4,9');
  });

  it('separates the blocked items from the ones that can be assigned', () => {
    const items = [
      assignmentItemFixture({ subjectId: 1, status: 'ASSIGNABLE' }),
      assignmentItemFixture({ subjectId: 2, status: 'BLOCKED', reason: 'SECTIONS_CLOSED' }),
    ];

    const { assignable, blocked } = splitAssignmentItems(items);

    expect(assignable.map((item) => item.subjectId)).toEqual([1]);
    expect(blocked.map((item) => item.subjectId)).toEqual([2]);
  });

  it('reads the list of items from the response envelope', () => {
    expect(assignmentItemsOf({ items: [assignmentItemFixture({ subjectId: 5 })] })).toHaveLength(1);
    expect(assignmentItemsOf(undefined)).toEqual([]);
  });

  it('describes a closed section with a neutral tone', () => {
    expect(blockReasonOf({ reason: 'SECTIONS_CLOSED' })).toEqual({
      tone: 'neutral',
      label: 'Cursada cerrada',
      text: 'La cursada de este período está cerrada.',
    });
  });

  it('tells how many partials are loaded and how many the new scheme admits for incompatible grades', () => {
    const reason = blockReasonOf(
      assignmentItemFixture({ reason: 'INCOMPATIBLE_GRADES', loadedExamCount: 3 }),
      evaluationSchemeFixture({ examCountExpected: 2 }),
    );

    expect(reason.tone).toBe('danger');
    expect(reason.label).toBe('Notas incompatibles');
    expect(reason.text).toBe('Tiene 3 parciales cargados y el esquema nuevo admite 2.');
  });

  it('shows Sin evaluación as the previous state of a subject that had no scheme', () => {
    const change = changeTextOf(assignmentItemFixture({ previousEvaluationSchemeId: null }), {
      previousScheme: undefined,
      nextScheme: evaluationSchemeFixture({ examCountExpected: 3 }),
    });

    expect(change).toBe('Sin evaluación → 3 parciales');
  });

  it('shows the partial count before and after when the subject already had a scheme', () => {
    const change = changeTextOf(assignmentItemFixture({ previousEvaluationSchemeId: 7 }), {
      previousScheme: evaluationSchemeFixture({ id: 7, examCountExpected: 2 }),
      nextScheme: evaluationSchemeFixture({ examCountExpected: 1 }),
    });

    expect(change).toBe('2 → 1 parcial');
  });

  it('lists the loaded partials, coursework and final grade of an item', () => {
    const summary = gradesSummaryOf(
      assignmentItemFixture({ hasLoadedGrades: true, loadedExamCount: 2, loadedCourseworkCount: 1, finalGradeLoaded: true }),
    );

    expect(summary).toBe('2 parciales · 1 TP · final cargado');
  });

  it('shows no grades summary when the item has no loaded grades', () => {
    expect(gradesSummaryOf(assignmentItemFixture({ hasLoadedGrades: false }))).toBe('');
  });
});

describe('toggleSubjectIds', () => {
  it('adds the subject ids that are not selected yet, keeping the ones already selected', () => {
    expect(toggleSubjectIds([1], [2])).toEqual([1, 2]);
  });

  it('removes the subject ids when all of them are already selected', () => {
    expect(toggleSubjectIds([1, 2, 3], [2])).toEqual([1, 3]);
  });

  it('selects every given subject when only some of them are selected', () => {
    expect(toggleSubjectIds([1], [1, 2, 3])).toEqual([1, 2, 3]);
  });

  it('clears the given subjects when every one of them is selected', () => {
    expect(toggleSubjectIds([1, 2, 3], [1, 2, 3])).toEqual([]);
  });
});
