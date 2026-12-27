import { describe, expect, it } from 'vitest';
import {
  applyMergeRuleToGroup,
  buildPublishComparisonRows,
  comparisonStateOf,
  differenceOf,
  mergeGroupsOf,
  normalizeMergeRules,
} from '@/features/academic-structure/lib/planMappingGrid';
import { mappingItemFixture } from '@/test/fixtures/academicResolutions';

const replacedInto = (fromSubjectId, toSubjectId = 4) =>
  mappingItemFixture({ kind: 'REPLACED', fromSubjectId, toSubjectId, approvalTransfer: true, carryRegularity: false });

describe('comparisonStateOf', () => {
  it('given a row with no kind change and no changes, when read, then it is marked as same', () => {
    expect(comparisonStateOf(mappingItemFixture()).key).toBe('same');
  });

  it('given a row with a field change, when read, then it is marked as modified', () => {
    expect(comparisonStateOf(mappingItemFixture({ changes: [{ field: 'YEAR', before: '1', after: '2' }] })).key).toBe('modified');
  });

  it('given an added row, when read, then it is marked as new', () => {
    expect(comparisonStateOf(mappingItemFixture({ kind: 'ADDED', fromSubjectId: null })).key).toBe('new');
  });
});

describe('mergeGroupsOf', () => {
  it('given two transferring rows into the same subject, when grouped, then they form one group', () => {
    const groups = mergeGroupsOf([replacedInto(3), replacedInto(5), mappingItemFixture({ kind: 'ADDED', toSubjectId: 6 })]);

    expect([...groups.values()]).toEqual([[0, 1]]);
  });

  it('given a single transferring row, when grouped, then there is no group', () => {
    expect(mergeGroupsOf([replacedInto(3)]).size).toBe(0);
  });

  it('given a replaced row without approval transfer, when grouped, then it does not count', () => {
    const notTransferring = mappingItemFixture({ kind: 'REPLACED', fromSubjectId: 5, toSubjectId: 4, approvalTransfer: false });

    expect(mergeGroupsOf([replacedInto(3), notTransferring]).size).toBe(0);
  });
});

describe('applyMergeRuleToGroup and normalizeMergeRules', () => {
  it('given a group, when a rule is applied, then only its members receive it', () => {
    const items = [replacedInto(3), replacedInto(5), mappingItemFixture({ kind: 'ADDED', toSubjectId: 6 })];

    const updated = applyMergeRuleToGroup(items, [0, 1], 'ANY');

    expect(updated.map((item) => item.mergeRule)).toEqual(['ANY', 'ANY', null]);
  });

  it('given a rule on a row that is no longer in a group, when normalized, then the rule is cleared', () => {
    const items = [{ ...replacedInto(3), mergeRule: 'ALL' }];

    expect(normalizeMergeRules(items)[0].mergeRule).toBeNull();
  });
});

describe('buildPublishComparisonRows', () => {
  it('given the vigente and the new plan, when built, then the rows carry both sides and their difference', () => {
    const rows = buildPublishComparisonRows({
      previousPlan: { totalCreditsRequired: 180, totalYears: 4 },
      plan: { totalCreditsRequired: 200, totalYears: 4 },
      previousSubjects: [{ id: 1 }, { id: 2 }],
      subjects: [{ id: 1 }, { id: 2 }, { id: 3 }],
    });

    expect(rows.map((row) => [row.field, differenceOf(row.today, row.next)])).toEqual([
      ['Materias del plan', 1],
      ['Créditos requeridos', 20],
      ['Años de duración', 0],
    ]);
  });
});
