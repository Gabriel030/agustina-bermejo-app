import { describe, expect, it } from 'vitest';
import { changedSubjectBody, hasSubjectChanges, subjectFormOf, validateSubjectForm } from './programSubjectEdit';

const SUBJECT = { id: 1, category: 'MANDATORY', curricularYear: 1, curricularTerm: 'SECOND', credits: 6, sortOrder: 2, electiveGroupId: null };

describe('programSubjectEdit', () => {
  it('givenUntouchedForm_whenBuildingBody_thenNothingChanged', () => {
    const form = subjectFormOf(SUBJECT);
    expect(changedSubjectBody(SUBJECT, form)).toEqual({});
    expect(hasSubjectChanges(SUBJECT, form)).toBe(false);
  });

  it('givenEditedYearAndTerm_whenBuildingBody_thenOnlyThoseFieldsAreSent', () => {
    const form = { ...subjectFormOf(SUBJECT), curricularYear: '2', curricularTerm: 'FIRST' };
    expect(changedSubjectBody(SUBJECT, form)).toEqual({ curricularYear: 2, curricularTerm: 'FIRST' });
  });

  it('givenYearAboveDuration_whenValidating_thenYearErrorIsReported', () => {
    const form = { ...subjectFormOf(SUBJECT), curricularYear: '5' };
    const errors = validateSubjectForm({ programSubject: SUBJECT, form, totalYears: 3, usesCredits: true });
    expect(errors.curricularYear).toBe('El año tiene que estar entre 1 y 3.');
  });

  it('givenAdditionalMandatorySubject_whenValidating_thenYearIsNotChecked', () => {
    const subject = { ...SUBJECT, category: 'ADDITIONAL_MANDATORY' };
    const form = { ...subjectFormOf(subject), curricularYear: '9' };
    expect(validateSubjectForm({ programSubject: subject, form, totalYears: 3, usesCredits: true })).toEqual({});
  });

  it('givenDecimalCredits_whenValidating_thenCreditsErrorIsReported', () => {
    const form = { ...subjectFormOf(SUBJECT), credits: '2.5' };
    expect(validateSubjectForm({ programSubject: SUBJECT, form, totalYears: 3, usesCredits: true }).credits).toBeDefined();
  });
});
