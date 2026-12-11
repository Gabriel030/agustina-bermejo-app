import { describe, expect, it } from 'vitest';
import { otherCohortCode, referenceCohort } from '@/lib/cohortReference';

const entry = (cohortCode) => ({ cohortCode });

describe('referenceCohort', () => {
  it('returnsTheCohortSharedByMostStudents', () => {
    expect(referenceCohort([entry('2022-1C'), entry('2022-1C'), entry('2020-1C')])).toBe('2022-1C');
  });

  it('returnsNullOnATie', () => {
    expect(referenceCohort([entry('2022-1C'), entry('2020-1C')])).toBeNull();
  });

  it('ignoresStudentsWithoutCohortAndReturnsNullWithoutAny', () => {
    expect(referenceCohort([entry(null), entry(undefined)])).toBeNull();
    expect(referenceCohort([entry(null), entry('2022-1C')])).toBe('2022-1C');
    expect(referenceCohort(undefined)).toBeNull();
  });
});

describe('otherCohortCode', () => {
  it('marksOnlyStudentsWhoseCohortDiffersFromTheReference', () => {
    expect(otherCohortCode(entry('2020-1C'), '2022-1C')).toBe('2020-1C');
    expect(otherCohortCode(entry('2022-1C'), '2022-1C')).toBeNull();
  });

  it('neverMarksStudentsWithoutCohortOrWithoutReference', () => {
    expect(otherCohortCode(entry(null), '2022-1C')).toBeNull();
    expect(otherCohortCode(entry('2020-1C'), null)).toBeNull();
  });
});
