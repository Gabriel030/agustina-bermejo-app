import { formatDecimal } from '@/lib/formatNumber';

export const REQUIREMENT_TYPE_OPTIONS = [
  { value: 'APPROVED', label: 'Aprobada' },
  { value: 'PASSED_COURSEWORK', label: 'Cursada regular o aprobada' },
];

const REQUIREMENT_TYPE_LABELS = {
  APPROVED: 'Aprobada',
  PASSED_COURSEWORK: 'Cursada regular o aprobada',
  NOT_REQUIRED: 'No exige',
};

export const MOMENT_REQUIREMENT_OPTIONS = [
  { value: 'NOT_REQUIRED', label: 'No exige' },
  { value: 'PASSED_COURSEWORK', label: 'Regularizada' },
  { value: 'APPROVED', label: 'Aprobada' },
];

export const REQUIREMENT_MOMENTS = [
  { field: 'requirementType', label: 'Para cursar', shortLabel: 'cursar' },
  { field: 'examRequirementType', label: 'Para rendir el final', shortLabel: 'rendir' },
  { field: 'promotionRequirementType', label: 'Para promocionar', shortLabel: 'promocionar' },
];

export const PROMOTION_BELOW_COURSE_MESSAGE = 'Para promocionar no puede exigir menos que para cursar.';

const REQUIREMENT_DEMAND = { NOT_REQUIRED: 0, PASSED_COURSEWORK: 1, APPROVED: 2 };

export function momentRequirementLabel(type) {
  return MOMENT_REQUIREMENT_OPTIONS.find((option) => option.value === type)?.label ?? type;
}

export function momentValues(source) {
  return {
    requirementType: source.requirementType,
    examRequirementType: source.examRequirementType ?? source.requirementType,
    promotionRequirementType: source.promotionRequirementType ?? source.requirementType,
  };
}

export function promotionBelowCourse({ requirementType, promotionRequirementType }) {
  return REQUIREMENT_DEMAND[promotionRequirementType] < REQUIREMENT_DEMAND[requirementType];
}

export function demandDifference(todayType, nextType) {
  return REQUIREMENT_DEMAND[nextType] > REQUIREMENT_DEMAND[todayType] ? 'Exige más' : 'Exige menos';
}

export function requirementLabel({ requirementType, minGrade }) {
  const base = REQUIREMENT_TYPE_LABELS[requirementType] ?? requirementType;
  return minGrade != null ? `${base} · nota mínima ${formatDecimal(minGrade)}` : base;
}

export function pluralize(count, singular, plural) {
  return count === 1 ? singular : plural;
}

export function joinNames(names) {
  if (names.length <= 1) return names.join('');
  return `${names.slice(0, -1).join(', ')} y ${names[names.length - 1]}`;
}

export function lastCreation(historyItems, prerequisiteProgramSubjectId) {
  return (historyItems ?? [])
    .filter(
      (entry) =>
        entry.action === 'CREATED' &&
        entry.relationKind === 'PREREQUISITE' &&
        entry.prerequisiteProgramSubjectId === prerequisiteProgramSubjectId,
    )
    .reduce((latest, entry) => (!latest || entry.occurredAt > latest.occurredAt ? entry : latest), null);
}
