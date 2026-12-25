import { describe, expect, it } from 'vitest';
import { computeEquivalenceEffect } from '@/features/workspace/lib/equivalenceEffect';

function subject(overrides) {
  return {
    programSubjectId: 1,
    subjectId: 10,
    subjectCode: 'MAT101',
    subjectName: 'Matemática I',
    credits: 6,
    category: 'MANDATORY',
    state: 'AVAILABLE',
    finalScore: null,
    equivalence: null,
    prerequisites: [],
    corequisites: [],
    blockedBy: [],
    ...overrides,
  };
}

function progressWith(usesCredits) {
  return {
    summary: {
      usesCredits,
      completionPercent: 0,
      accumulatedCredits: 12,
      requiredCredits: 60,
      mandatoryTotal: 4,
      mandatoryApproved: 1,
      averageScore: 8,
      counts: { approved: 1 },
    },
    subjects: [subject()],
  };
}

describe('computeEquivalenceEffect', () => {
  it('given a career that uses credits, when the effect is computed, then it carries the credits before and after', () => {
    const effect = computeEquivalenceEffect(progressWith(true), 1, 8);

    expect(effect.usesCredits).toBe(true);
    expect(effect.creditsBefore).toBe(12);
    expect(effect.creditsAfter).toBe(18);
  });

  it('given a career without credits, when the effect is computed, then it reports that credits are not used', () => {
    const effect = computeEquivalenceEffect(progressWith(false), 1, 8);

    expect(effect.usesCredits).toBe(false);
    expect(effect.percentAfter).toBeGreaterThan(effect.percentBefore);
  });
});
