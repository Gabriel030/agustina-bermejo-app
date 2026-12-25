import {
  BASE_INSTANCE_OPTIONS,
  formatThreshold,
  instanceLabelOfValue,
  instanceValueOf,
  operatorLabelOf,
  outcomeLabelOf,
  parseInstanceValue,
} from './gradingRuleSetLabels';

const GRADE_PATTERN = /^\d+([.,]\d{1,2})?$/;
const LAST_NUMBER_OFFSET = 1;
let lastKey = 0;

function nextKey(prefix) {
  lastKey += 1;
  return `${prefix}-${lastKey}`;
}

export function blankCondition() {
  return { key: nextKey('condition'), instance: 'EXAM:1', operator: 'GREATER_OR_EQUAL', threshold: '' };
}

export function blankRule() {
  return { key: nextKey('rule'), name: '', outcome: '', connector: 'AND', conditions: [blankCondition()], finalGradeFrom: [], otherwise: false };
}

function conditionFromResponse(condition) {
  return {
    key: nextKey('condition'),
    instance: instanceValueOf(condition.instance.kind, condition.instance.number),
    operator: condition.operator,
    threshold: String(condition.threshold),
  };
}

function ruleFromResponse(rule) {
  return {
    key: nextKey('rule'),
    name: rule.name,
    outcome: rule.outcome,
    connector: rule.connector,
    conditions: rule.conditions.map(conditionFromResponse),
    finalGradeFrom: rule.finalGradeFrom,
    otherwise: rule.otherwise,
  };
}

export function formFromDetail(detail) {
  const version = detail.draftVersion ?? detail.publishedVersion;
  return { name: detail.name, rules: version ? version.rules.map(ruleFromResponse) : [] };
}

export function publishedRulesOf(detail) {
  return detail.publishedVersion ? detail.publishedVersion.rules.map(ruleFromResponse) : [];
}

function parseGradeText(text) {
  return Number(String(text).trim().replace(',', '.'));
}

export function isValidGrade(text) {
  const trimmed = String(text).trim();
  if (!GRADE_PATTERN.test(trimmed)) return false;
  const grade = parseGradeText(trimmed);
  return grade >= 1 && grade <= 10;
}

function conditionRequestOf(condition) {
  return {
    instance: parseInstanceValue(condition.instance),
    operator: condition.operator,
    threshold: parseGradeText(condition.threshold),
  };
}

export function ruleRequestOf(rule) {
  return {
    name: rule.name,
    outcome: rule.outcome,
    connector: rule.connector,
    conditions: rule.otherwise ? [] : rule.conditions.map(conditionRequestOf),
    finalGradeFrom: rule.finalGradeFrom,
  };
}

export function saveDraftRequestOf(form, revision) {
  return { name: form.name, revision, rules: form.rules.map(ruleRequestOf) };
}

export function payloadOf(form) {
  return JSON.stringify({ name: form.name, rules: form.rules.map(ruleRequestOf) });
}

export function ruleNameFieldId(index) {
  return `grading-rule-${index}-name`;
}

export function ruleOutcomeFieldId(index) {
  return `grading-rule-${index}-outcome`;
}

export function addConditionFieldId(index) {
  return `grading-rule-${index}-add-condition`;
}

export function thresholdFieldId(index, conditionIndex) {
  return `grading-rule-${index}-condition-${conditionIndex}-threshold`;
}

export const SET_NAME_FIELD_ID = 'grading-rule-set-name';

function thresholdMessageOf(text, ruleNumber, conditionNumber) {
  if (String(text).trim() === '') return `Falta la nota de la condición ${conditionNumber} de la regla ${ruleNumber}.`;
  return `La nota de la condición ${conditionNumber} de la regla ${ruleNumber} tiene que estar entre 1 y 10, con hasta 2 decimales.`;
}

function conditionErrorsOf(rule, ruleIndex) {
  return rule.conditions
    .map((condition, conditionIndex) => ({ condition, conditionIndex }))
    .filter(({ condition }) => !isValidGrade(condition.threshold))
    .map(({ condition, conditionIndex }) => ({
      fieldId: thresholdFieldId(ruleIndex, conditionIndex),
      message: thresholdMessageOf(condition.threshold, ruleIndex + LAST_NUMBER_OFFSET, conditionIndex + LAST_NUMBER_OFFSET),
    }));
}

function ruleErrorsOf(rule, ruleIndex) {
  if (rule.otherwise) return [];
  const ruleNumber = ruleIndex + LAST_NUMBER_OFFSET;
  const nameErrors = rule.name.trim() === '' ? [{ fieldId: ruleNameFieldId(ruleIndex), message: `Escribí un nombre para la regla ${ruleNumber}.` }] : [];
  const outcomeErrors = rule.outcome === '' ? [{ fieldId: ruleOutcomeFieldId(ruleIndex), message: `Elegí un resultado para la regla ${ruleNumber}.` }] : [];
  const conditionCountErrors =
    rule.conditions.length === 0 ? [{ fieldId: addConditionFieldId(ruleIndex), message: `La regla ${ruleNumber} necesita al menos una condición.` }] : [];
  return [...nameErrors, ...outcomeErrors, ...conditionCountErrors, ...conditionErrorsOf(rule, ruleIndex)];
}

export function validateGradingRuleSet(form) {
  const nameErrors = form.name.trim() === '' ? [{ fieldId: SET_NAME_FIELD_ID, message: 'Escribí un nombre para el conjunto.' }] : [];
  return [...nameErrors, ...form.rules.flatMap((rule, ruleIndex) => ruleErrorsOf(rule, ruleIndex))];
}

export function addRule(rules) {
  const otherwiseRule = rules.at(-1);
  return [...rules.slice(0, -1), blankRule(), otherwiseRule];
}

export function removeRule(rules, index) {
  return rules.filter((_, position) => position !== index);
}

export function moveRule(rules, index, direction) {
  const target = index + direction;
  const lastMovable = rules.length - 1 - LAST_NUMBER_OFFSET;
  if (target < 0 || target > lastMovable) return rules;
  const moved = [...rules];
  [moved[index], moved[target]] = [moved[target], moved[index]];
  return moved;
}

export function replaceRule(rules, index, update) {
  return rules.map((rule, position) => (position === index ? update(rule) : rule));
}

export function addConditionTo(rule) {
  return { ...rule, conditions: [...rule.conditions, blankCondition()] };
}

export function removeConditionFrom(rule, conditionIndex) {
  return { ...rule, conditions: rule.conditions.filter((_, position) => position !== conditionIndex) };
}

export function replaceCondition(rule, conditionIndex, changes) {
  return {
    ...rule,
    conditions: rule.conditions.map((condition, position) => (position === conditionIndex ? { ...condition, ...changes } : condition)),
  };
}

export function ruleSentenceOf(rule) {
  const outcome = outcomeLabelOf(rule.outcome) || 'Sin resultado';
  if (rule.otherwise) return `En cualquier otro caso → ${outcome}`;
  const parts = rule.conditions.map(
    (condition) => `${instanceLabelOfValue(condition.instance)} ${operatorLabelOf(condition.operator)} ${formatThreshold(condition.threshold)}`,
  );
  const quantifier = rule.connector === 'AND' ? 'todas las condiciones' : 'alguna de las condiciones';
  const joiner = rule.connector === 'AND' ? ' y ' : ' o ';
  return `Si se cumple ${quantifier}: ${parts.join(joiner)} → ${outcome}`;
}

function ruleComparisonRow(published, draft, index) {
  const key = `rule-${index}`;
  if (!published) {
    return { key, label: `Regla ${index + LAST_NUMBER_OFFSET}`, today: '—', next: ruleSentenceOf(draft), difference: 'Regla nueva' };
  }
  if (!draft) {
    return { key, label: `Regla ${index + LAST_NUMBER_OFFSET}`, today: ruleSentenceOf(published), next: '—', difference: 'Regla quitada' };
  }
  const label = `Regla ${index + LAST_NUMBER_OFFSET} · ${draft.name || published.name}`;
  const unchanged = JSON.stringify(ruleRequestOf(published)) === JSON.stringify(ruleRequestOf(draft));
  return {
    key,
    label,
    today: ruleSentenceOf(published),
    next: ruleSentenceOf(draft),
    difference: unchanged ? 'Sin cambios' : 'Cambia',
    unchanged,
  };
}

export function comparisonRowsOf({ publishedName, form, publishedRules }) {
  const nameRows =
    form.name === publishedName ? [] : [{ key: 'name', label: 'Nombre del conjunto', today: publishedName, next: form.name, difference: 'Cambia' }];
  const ruleCount = Math.max(publishedRules.length, form.rules.length);
  const ruleRows = Array.from({ length: ruleCount }, (_, index) => ruleComparisonRow(publishedRules[index], form.rules[index], index));
  return [...nameRows, ...ruleRows];
}

export function changeCountOf(rows) {
  return rows.filter((row) => !row.unchanged).length;
}

export function instanceOptionsFor(rules) {
  const usedValues = [...new Set(rules.flatMap((rule) => rule.conditions.map((condition) => condition.instance)))];
  const unknownOptions = usedValues
    .filter((value) => !BASE_INSTANCE_OPTIONS.some((option) => option.value === value))
    .map((value) => ({ value }));
  return [...BASE_INSTANCE_OPTIONS, ...unknownOptions];
}
