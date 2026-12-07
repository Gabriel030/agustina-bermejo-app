import { pluralize } from '@/features/academic-structure/lib/preceptorCoverage';

export const REPLACEMENT_GROUP_FILTERS = [
  { value: 'CURRENT', label: 'Vigentes' },
  { value: 'UPCOMING', label: 'Próximos' },
  { value: 'PAST', label: 'Vencidos o finalizados' },
];

export const REPLACEMENT_DEFAULT_GROUP = 'CURRENT';

const PAST_PHASES = ['EXPIRED', 'ENDED_EARLY', 'CANCELLED'];

export function replacementGroupOf(coverage) {
  if (coverage.phase === 'CURRENT' || coverage.phase === 'UPCOMING') return coverage.phase;
  return PAST_PHASES.includes(coverage.phase) ? 'PAST' : null;
}

export function replacementsInGroup(coverages, group) {
  return coverages.filter((coverage) => replacementGroupOf(coverage) === group);
}

export function replacementGroupCounts(coverages) {
  return Object.fromEntries(REPLACEMENT_GROUP_FILTERS.map(({ value }) => [value, replacementsInGroup(coverages, value).length]));
}

export function replacementCommissionCount(coverage) {
  return coverage.subjectSectionIds.length + coverage.courseSectionIds.length + coverage.programCohortIds.length;
}

export function replacementCommissionsLabel(coverage) {
  const count = replacementCommissionCount(coverage);
  return `${count} ${pluralize(count, 'comisión o cohorte', 'comisiones o cohortes')}`;
}

export function todayIso(now = new Date()) {
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  return `${now.getFullYear()}-${month}-${day}`;
}

export function daysBetween(fromIso, toIso) {
  const [fromYear, fromMonth, fromDay] = fromIso.split('-').map(Number);
  const [toYear, toMonth, toDay] = toIso.split('-').map(Number);
  return Math.round((Date.UTC(toYear, toMonth - 1, toDay) - Date.UTC(fromYear, fromMonth - 1, fromDay)) / 86_400_000);
}

export function formatIsoDate(iso) {
  const [year, month, day] = iso.slice(0, 10).split('-');
  return `${day}/${month}/${year}`;
}

export function replacementStatus(coverage, today = todayIso()) {
  if (coverage.phase === 'CURRENT') {
    const days = daysBetween(today, coverage.endsOn);
    const remaining = days === 0 ? 'vence hoy' : `vence en ${days} ${pluralize(days, 'día', 'días')}`;
    return { tone: 'success', text: `Vigente · ${remaining}` };
  }
  if (coverage.phase === 'UPCOMING') {
    const days = daysBetween(today, coverage.startsOn);
    const remaining = days === 0 ? 'empieza hoy' : `empieza en ${days} ${pluralize(days, 'día', 'días')}`;
    return { tone: 'accent', text: `Próximo · ${remaining}` };
  }
  if (coverage.phase === 'ENDED_EARLY') {
    return { tone: 'neutral', text: `Finalizado el ${formatIsoDate(coverage.closedAt)}` };
  }
  if (coverage.phase === 'CANCELLED') return { tone: 'neutral', text: 'Cancelado' };
  return { tone: 'neutral', text: 'Vencido' };
}

export function replacementActionFor(coverage) {
  if (coverage.phase === 'CURRENT') return 'end';
  if (coverage.phase === 'UPCOMING') return 'cancel';
  return null;
}

export const REPLACEMENT_ACTION_LABELS = {
  end: 'Finalizar',
  cancel: 'Cancelar reemplazo',
};

export function replacementDescription(coverage, action) {
  if (action === 'end') {
    return `${coverage.replacementName} deja de ver las comisiones de ${coverage.holderName} desde hoy. Las solicitudes pendientes no se mueven. No se puede deshacer: si hace falta, creá otro reemplazo.`;
  }
  return `${coverage.replacementName} no va a ver las comisiones de ${coverage.holderName} desde el ${formatIsoDate(coverage.startsOn)}. Si hace falta, creá otro reemplazo.`;
}

export function replacementSuccessMessage(coverage, action) {
  if (action === 'end') {
    return `Reemplazo finalizado. ${coverage.replacementName} deja de ver las comisiones de ${coverage.holderName}.`;
  }
  return `Reemplazo cancelado. ${coverage.replacementName} no verá las comisiones de ${coverage.holderName}.`;
}
