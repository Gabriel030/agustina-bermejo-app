import { formatDecimal } from '@/lib/formatNumber';

export const REQUIREMENT_TYPE_OPTIONS = [
  { value: 'APPROVED', label: 'Aprobada' },
  { value: 'PASSED_COURSEWORK', label: 'Cursada regular o aprobada' },
];

const REQUIREMENT_TYPE_LABELS = {
  APPROVED: 'Aprobada',
  PASSED_COURSEWORK: 'Cursada regular o aprobada',
};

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
