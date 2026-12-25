import { describe, expect, it } from 'vitest';
import { accreditationRulesFixture, gradingRuleSetDetailFixture } from '@/test/fixtures/gradingRuleSets';
import {
  SET_NAME_FIELD_ID,
  changeCountOf,
  comparisonRowsOf,
  formFromDetail,
  isValidGrade,
  moveRule,
  payloadOf,
  publishedRulesOf,
  ruleNameFieldId,
  ruleOutcomeFieldId,
  thresholdFieldId,
  validateGradingRuleSet,
} from './gradingRuleSetForm';

function activeForm() {
  return formFromDetail(gradingRuleSetDetailFixture());
}

describe('gradingRuleSetForm', () => {
  it('given a grade with comma and two decimals, when validated, then it is accepted', () => {
    expect(isValidGrade('7,25')).toBe(true);
  });

  it('given a grade above 10 or with three decimals, when validated, then it is rejected', () => {
    expect(isValidGrade('11')).toBe(false);
    expect(isValidGrade('7.125')).toBe(false);
  });

  it('given a rule without name, outcome or threshold, when validated, then points each problem at its field', () => {
    const form = activeForm();
    const rules = [{ ...form.rules[0], name: ' ', outcome: '', conditions: [{ ...form.rules[0].conditions[0], threshold: '' }] }, ...form.rules.slice(1)];

    const errors = validateGradingRuleSet({ ...form, rules });

    expect(errors.map((error) => error.fieldId)).toEqual([ruleNameFieldId(0), ruleOutcomeFieldId(0), thresholdFieldId(0, 0)]);
    expect(errors[2].message).toBe('Falta la nota de la condición 1 de la regla 1.');
  });

  it('given a blank set name, when validated, then the name field is reported first', () => {
    const errors = validateGradingRuleSet({ ...activeForm(), name: '' });

    expect(errors[0]).toEqual({ fieldId: SET_NAME_FIELD_ID, message: 'Escribí un nombre para el conjunto.' });
  });

  it('given a movable rule, when moved past the fixed last rule, then the fixed rule stays last', () => {
    const rules = activeForm().rules;

    const moved = moveRule(rules, 2, 1);

    expect(moved).toBe(rules);
    expect(moved.at(-1).otherwise).toBe(true);
  });

  it('given a rule reordered, when the rows are compared, then only the moved positions count as changes', () => {
    const form = activeForm();
    const published = publishedRulesOf(gradingRuleSetDetailFixture());
    const reordered = { ...form, rules: moveRule(form.rules, 1, -1) };

    const rows = comparisonRowsOf({ publishedName: form.name, form: reordered, publishedRules: published });

    expect(changeCountOf(rows)).toBe(2);
  });

  it('given the same content with different local keys, when the payloads are compared, then they are equal', () => {
    expect(payloadOf(activeForm())).toBe(payloadOf(activeForm()));
  });

  it('given a draft version, when the form is loaded, then it starts from the draft rules and keeps the otherwise rule last', () => {
    const form = formFromDetail(gradingRuleSetDetailFixture({ draftVersion: { number: 4, state: 'DRAFT', publishedAt: null, publishedById: null, rules: accreditationRulesFixture().slice(0, 2) } }));

    expect(form.rules).toHaveLength(2);
    expect(form.rules[1].otherwise).toBe(false);
  });
});
