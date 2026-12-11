const INSTITUTION_TIME_ZONE = 'America/Argentina/Buenos_Aires';
const dayFormat = new Intl.DateTimeFormat('en-CA', { timeZone: INSTITUTION_TIME_ZONE, year: 'numeric', month: '2-digit', day: '2-digit' });

const KIND_LABEL = { TP: 'Entrega', EXAM: 'Evaluación', FINAL: 'Mesa de examen' };
const WEEKDAYS = ['domingo', 'lunes', 'martes', 'miércoles', 'jueves', 'viernes', 'sábado'];
const MONTHS = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'];
const DAY_MS = 86_400_000;

export function todayKey(now = new Date()) {
  return dayFormat.format(now);
}

function parseDateKey(key) {
  const [year, month, day] = key.split('-').map(Number);
  return new Date(year, month - 1, day);
}

export function daysBetween(fromKey, toKey) {
  return Math.round((parseDateKey(toKey) - parseDateKey(fromKey)) / DAY_MS);
}

export function untilLabel(days) {
  if (days === 0) return 'hoy';
  if (days === 1) return 'mañana';
  return `en ${days} días`;
}

export function describeEvaluationDates(dates, todayKey) {
  const nextIndex = dates.findIndex((item) => item.date && item.date >= todayKey);
  return dates.map((item, index) => {
    const base = { ...item, kindLabel: KIND_LABEL[item.kind] ?? 'Evaluación' };
    if (!item.date) return { ...base, state: 'TO_CONFIRM' };
    const parsed = parseDateKey(item.date);
    const dateParts = {
      day: String(parsed.getDate()).padStart(2, '0'),
      month: MONTHS[parsed.getMonth()],
      weekday: WEEKDAYS[parsed.getDay()],
      year: item.date.slice(0, 4) === todayKey.slice(0, 4) ? null : item.date.slice(0, 4),
    };
    if (item.date < todayKey) return { ...base, ...dateParts, state: 'DONE' };
    if (index === nextIndex) return { ...base, ...dateParts, state: 'NEXT', until: untilLabel(daysBetween(todayKey, item.date)) };
    return { ...base, ...dateParts, state: 'PENDING' };
  });
}
