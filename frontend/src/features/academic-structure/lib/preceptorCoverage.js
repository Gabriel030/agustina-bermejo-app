export const COVERAGE_PAGE_SIZE = 20;

export const COVERAGE_STATUS_FILTERS = [
  { value: 'WITHOUT_ACTIVE_PRECEPTOR', label: 'Sin preceptor activo' },
  { value: 'WITH_ACTIVE_REPLACEMENT', label: 'Con reemplazo vigente' },
  { value: 'ALL', label: 'Todas' },
];

export const COVERAGE_DEFAULT_STATUS = 'WITHOUT_ACTIVE_PRECEPTOR';

export const COVERAGE_KIND_OPTIONS = [
  { value: 'ALL', label: 'Todos' },
  { value: 'SUBJECT_SECTION', label: 'Comisión de carrera' },
  { value: 'COURSE_SECTION', label: 'Comisión de curso' },
  { value: 'PROGRAM_COHORT', label: 'Cohorte' },
  { value: 'COURSE', label: 'Curso' },
];

export const COVERAGE_DEFAULT_KIND = 'ALL';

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
