const CHANGE_FIELD_LABELS = {
  YEAR: 'Año',
  TERM: 'Cuatrimestre',
  RECURRENCE: 'Recurrencia',
  CREDITS: 'Créditos',
  CATEGORY: 'Categoría',
};

export const MERGE_GROUP_OPTIONS = [
  { value: 'NONE', label: 'Sin fusión' },
  { value: 'ALL', label: 'Todas aprobadas' },
  { value: 'ANY', label: 'Alcanza con una' },
];

export function comparisonStateOf(item) {
  if (item.kind === 'ADDED') return { key: 'new', label: 'Nueva', tone: 'accent' };
  if (item.kind === 'REMOVED') return { key: 'removed', label: 'Se quita', tone: 'danger' };
  if (item.kind === 'REPLACED') return { key: 'replaced', label: 'Reemplazada', tone: 'warning' };
  if (item.kind === 'EQUIVALENT') return { key: 'equivalent', label: 'Equivalente', tone: 'accent' };
  if (item.changes?.length > 0) return { key: 'modified', label: 'Modificada', tone: 'warning' };
  return { key: 'same', label: 'Igual', tone: 'success' };
}

export function changeLinesOf(item) {
  return (item.changes ?? []).map((change) => `${CHANGE_FIELD_LABELS[change.field] ?? change.field}: ${change.before ?? '—'} → ${change.after ?? '—'}`);
}

export function subjectSnapshotOf(subject) {
  if (!subject) return 'Sin materia';
  const year = subject.curricularYear ? `${subject.curricularYear}º año` : 'Sin año';
  const term = subject.curricularTerm ?? 'Sin cuatrimestre';
  const credits = subject.credits != null ? `${subject.credits} créditos` : 'Sin créditos';
  return `${year} · ${term} · ${credits}`;
}

export function indexBySubjectId(subjects) {
  return new Map((subjects ?? []).map((subject) => [subject.subjectId, subject]));
}

function transfersApproval(item) {
  if (item.toSubjectId == null) return false;
  if (item.kind === 'SAME' || item.kind === 'EQUIVALENT') return true;
  return item.kind === 'REPLACED' && item.approvalTransfer === true;
}

export function mergeGroupsOf(items) {
  const indexesByTarget = new Map();
  items.forEach((item, index) => {
    if (!transfersApproval(item)) return;
    indexesByTarget.set(item.toSubjectId, [...(indexesByTarget.get(item.toSubjectId) ?? []), index]);
  });
  return new Map([...indexesByTarget].filter(([, indexes]) => indexes.length > 1));
}

export function groupRuleOf(items, indexes) {
  return items[indexes[0]].mergeRule ?? 'NONE';
}

export function applyMergeRuleToGroup(items, indexes, rule) {
  const mergeRule = rule === 'NONE' ? null : rule;
  return items.map((item, index) => (indexes.includes(index) ? { ...item, mergeRule } : item));
}

export function normalizeMergeRules(items) {
  const groupedIndexes = new Set([...mergeGroupsOf(items).values()].flat());
  return items.map((item, index) => (groupedIndexes.has(index) ? item : { ...item, mergeRule: null }));
}

export function buildPublishComparisonRows({ previousPlan, plan, previousSubjects, subjects }) {
  return [
    { field: 'Materias del plan', today: previousSubjects.length, next: subjects.length },
    { field: 'Créditos requeridos', today: previousPlan?.totalCreditsRequired ?? null, next: plan.totalCreditsRequired ?? null },
    { field: 'Años de duración', today: previousPlan?.totalYears ?? null, next: plan.totalYears ?? null },
  ];
}

export function differenceOf(today, next) {
  if (typeof today !== 'number' || typeof next !== 'number') return null;
  return next - today;
}
