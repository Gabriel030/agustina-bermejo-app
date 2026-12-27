import { localIsoDate } from '@/lib/calendario';

export const CALENDAR_EVENT_TYPES = ['CLASS', 'HOLIDAY', 'EXAM_BOARD', 'EVALUATION', 'DUE_DATE'];
const INSTITUTION_TIME_ZONE = 'America/Argentina/Buenos_Aires';
const institutionDayFormat = new Intl.DateTimeFormat('en-CA', {
  timeZone: INSTITUTION_TIME_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
});

const WEEKDAYS_LONG = ['domingo', 'lunes', 'martes', 'miércoles', 'jueves', 'viernes', 'sábado'];
const MONTHS_LONG = [
  'enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio',
  'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre',
];
const WEEKDAY_INITIALS_MONDAY_FIRST = ['L', 'M', 'M', 'J', 'V', 'S', 'D'];
export const WEEK_STARTS = { MONDAY: 1, SUNDAY: 0 };
export const WEEKDAY_INITIALS = WEEKDAY_INITIALS_MONDAY_FIRST;

export function weekdayInitials(weekStart = WEEK_STARTS.MONDAY) {
  return weekStart === WEEK_STARTS.SUNDAY ? ['D', ...WEEKDAY_INITIALS_MONDAY_FIRST.slice(0, 6)] : WEEKDAY_INITIALS_MONDAY_FIRST;
}

export function weekdayInitial(date) {
  return WEEKDAY_INITIALS_MONDAY_FIRST[(date.getDay() + 6) % 7];
}

export function institutionTodayKey(now = new Date()) {
  return institutionDayFormat.format(now);
}

export function institutionToday(now = new Date()) {
  return parseDateKey(institutionTodayKey(now));
}

export function parseDateKey(key) {
  const [year, month, day] = key.split('-').map(Number);
  return new Date(year, month - 1, day);
}

export function addDays(date, amount) {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate() + amount);
}

export function startOfWeek(date, weekStart = WEEK_STARTS.MONDAY) {
  return addDays(date, -((date.getDay() - weekStart + 7) % 7));
}

export function weekDayKeys(date, weekStart = WEEK_STARTS.MONDAY) {
  const start = startOfWeek(date, weekStart);
  return Array.from({ length: 7 }, (_, index) => localIsoDate(addDays(start, index)));
}

export function monthRange(date, weekStart = WEEK_STARTS.MONDAY) {
  const first = new Date(date.getFullYear(), date.getMonth(), 1);
  const last = new Date(date.getFullYear(), date.getMonth() + 1, 0);
  const start = startOfWeek(first, weekStart);
  const end = addDays(startOfWeek(last, weekStart), 6);
  const dayCount = Math.round((end - start) / 86_400_000) + 1;
  const days = Array.from({ length: dayCount }, (_, index) => localIsoDate(addDays(start, index)));
  return { from: days[0], to: days[days.length - 1], days };
}

export function monthKeyOf(date) {
  return localIsoDate(date).slice(0, 7);
}

export function shiftMonth(date, amount, today) {
  const target = new Date(date.getFullYear(), date.getMonth() + amount, 1);
  return monthKeyOf(target) === monthKeyOf(today) ? today : target;
}

export function shiftSelection(date, view, amount, today) {
  if (view === 'week') return addDays(date, amount * 7);
  return shiftMonth(date, amount, today);
}

export function formatMonthTitle(date) {
  return `${MONTHS_LONG[date.getMonth()]} de ${date.getFullYear()}`;
}

export function formatWeekTitle(date, weekStart = WEEK_STARTS.MONDAY) {
  const days = weekDayKeys(date, weekStart).map(parseDateKey);
  const first = days[0];
  const last = days[6];
  if (first.getMonth() === last.getMonth()) {
    return `${first.getDate()} al ${last.getDate()} de ${MONTHS_LONG[last.getMonth()]} de ${last.getFullYear()}`;
  }
  return `${first.getDate()} de ${MONTHS_LONG[first.getMonth()]} al ${last.getDate()} de ${MONTHS_LONG[last.getMonth()]} de ${last.getFullYear()}`;
}

export function formatDayLong(key, todayKey) {
  const date = parseDateKey(key);
  const base = `${WEEKDAYS_LONG[date.getDay()]} ${date.getDate()} de ${MONTHS_LONG[date.getMonth()]}`;
  return key === todayKey ? `${base}, hoy` : base;
}

export function formatAgendaDayTitle(key, todayKey) {
  const base = formatDayLong(key, null);
  return key === todayKey ? `${base} · hoy` : base;
}

export function formatUpdatedAt(generatedAt, todayKey) {
  if (!generatedAt) return null;
  const time = generatedAt.slice(11, 16);
  const day = generatedAt.slice(0, 10);
  if (day === todayKey) return `Actualizado hoy ${time}`;
  const [, month, dayOfMonth] = day.split('-');
  return `Actualizado el ${dayOfMonth}/${month} ${time}`;
}

export function filterCalendarEvents(events, { types, subject }) {
  return events.filter((event) => {
    if (!types.has(event.type)) return false;
    if (event.type === 'HOLIDAY' || !subject) return true;
    return event.subjectName === subject;
  });
}

export function groupEventsByDay(events) {
  return events.reduce((groups, event) => {
    const list = groups.get(event.date) ?? [];
    list.push(event);
    groups.set(event.date, list);
    return groups;
  }, new Map());
}

export function subjectNamesOf(events) {
  return [...new Set(events.map((event) => event.subjectName).filter(Boolean))].sort((a, b) => a.localeCompare(b, 'es'));
}

export function countEventsByType(events, monthKey, subject) {
  const counts = { CLASS: 0, HOLIDAY: 0, EXAM_BOARD: 0, EVALUATION: 0, DUE_DATE: 0 };
  events.forEach((event) => {
    if (!event.date.startsWith(monthKey)) return;
    if (event.type !== 'HOLIDAY' && subject && event.subjectName !== subject) return;
    if (event.type in counts) counts[event.type] += 1;
  });
  return counts;
}
