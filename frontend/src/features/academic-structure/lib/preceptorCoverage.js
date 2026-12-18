export const COVERAGE_PAGE_SIZE = 20;

export const COVERAGE_STATUS_FILTERS = [
  { value: 'ALL', label: 'Todas' },
  { value: 'WITHOUT_ACTIVE_PRECEPTOR', label: 'Sin preceptor activo' },
  { value: 'WITH_ACTIVE_REPLACEMENT', label: 'Con reemplazo vigente' },
];

export const COVERAGE_DEFAULT_STATUS = 'ALL';

export const COVERAGE_KIND_OPTIONS = [
  { value: 'SUBJECT_SECTION', label: 'Materia' },
  { value: 'COURSE_SECTION', label: 'Curso' },
  { value: 'PROGRAM_COHORT', label: 'Cohorte' },
  { value: 'COURSE', label: 'Curso sin comisiones' },
];

export function coverageKindLabel(kind) {
  return COVERAGE_KIND_OPTIONS.find((option) => option.value === kind)?.label ?? kind;
}

export function singleCoverageKind(filters) {
  const selected = filters.find((filter) => filter.id === 'kind')?.value ?? [];
  return selected.length === 1 ? selected[0] : 'ALL';
}

export function coverageWarning(count) {
  if (count === 1) return '1 comisión sin preceptor activo: asignale uno para que haya quien cargue asistencia.';
  return `${count} comisiones sin preceptor activo: asignales uno para que haya quien cargue asistencia.`;
}

export const COVERAGE_ACCESS_DENIED_TITLE = 'No tenés permiso para esta pantalla';

export function coverageTargetId(target) {
  return `${target.kind}:${target.targetId}`;
}

export function isSelectableTarget(target) {
  return target.status === 'WITHOUT_ACTIVE_PRECEPTOR';
}

export function previousHolderNames(target) {
  return target.previousHolders.map((holder) => holder.personName);
}

export function latestWithdrawalDate(target) {
  const dates = target.previousHolders.map((holder) => holder.withdrawnAt).filter(Boolean).sort();
  return dates.length ? dates.at(-1) : null;
}

export function formatWithdrawalDay(value) {
  const [, month, day] = value.split('T')[0].split('-');
  return `${day}/${month}`;
}

export function pluralize(count, singular, plural) {
  return count === 1 ? singular : plural;
}

export function selectionSummary(count) {
  return `${count} ${pluralize(count, 'seleccionada', 'seleccionadas')}`;
}

export function targetsLabel(count) {
  return `${count} ${pluralize(count, 'comisión o cohorte', 'comisiones o cohortes')}`;
}

export function reassignedSummary({ reassignedCount, alreadyAssignedCount }, preceptorName) {
  const reassigned = `Reasignaste ${reassignedCount} ${pluralize(reassignedCount, 'comisión o cohorte', 'comisiones o cohortes')} a ${preceptorName}.`;
  if (alreadyAssignedCount === 0) return reassigned;
  return `${reassigned} ${alreadyAssignedCount} ${pluralize(alreadyAssignedCount, 'ya la tenía', 'ya las tenía')} asignada.`;
}

export function buildCoverageChangeRows(targets, preceptorName) {
  return targets.map((target) => {
    const holders = previousHolderNames(target);
    const today = holders.length ? `${holders.join(', ')} (dado de baja)` : 'Sin preceptor';
    return {
      key: coverageTargetId(target),
      label: target.name,
      today,
      next: preceptorName,
      difference: 'Cambia',
    };
  });
}

export function preceptorFullName(preceptor) {
  return `${preceptor.nombre} ${preceptor.apellido}`.trim();
}
