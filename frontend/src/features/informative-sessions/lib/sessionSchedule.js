import { describeSessionDate } from '@/features/enrollment';

const TIME_ZONE = 'America/Argentina/Buenos_Aires';
const ZONE_DESIGNATOR = /(Z|[+-]\d{2}:\d{2})$/;
const DEFAULT_OFFSET = '-03:00';

const DATE_FIELD_FORMAT = new Intl.DateTimeFormat('en-CA', { year: 'numeric', month: '2-digit', day: '2-digit', timeZone: TIME_ZONE });
const TIME_FIELD_FORMAT = new Intl.DateTimeFormat('en-GB', { hour: '2-digit', minute: '2-digit', hourCycle: 'h23', timeZone: TIME_ZONE });

export const SESSIONS_FROM = '2000-01-01';

export function toInstant(scheduledAt) {
  return new Date(ZONE_DESIGNATOR.test(scheduledAt) ? scheduledAt : `${scheduledAt}${DEFAULT_OFFSET}`);
}

export function toDateField(scheduledAt) {
  return DATE_FIELD_FORMAT.format(toInstant(scheduledAt));
}

export function toTimeField(scheduledAt) {
  return TIME_FIELD_FORMAT.format(toInstant(scheduledAt));
}

export function toScheduledAt(date, time) {
  return `${date}T${time}:00`;
}

export function isFutureSchedule(date, time, now = Date.now()) {
  return new Date(`${toScheduledAt(date, time)}${DEFAULT_OFFSET}`).getTime() > now;
}

function byDate(direction) {
  return (a, b) => direction * (toInstant(a.scheduledAt) - toInstant(b.scheduledAt)) || a.id - b.id;
}

export function partitionSessions(scheduled = [], cancelled = [], now = Date.now()) {
  const isPast = (session) => toInstant(session.scheduledAt).getTime() < now;
  return {
    upcoming: scheduled.filter((session) => !isPast(session)).sort(byDate(1)),
    past: scheduled.filter(isPast).sort(byDate(-1)),
    cancelled: [...cancelled].sort(byDate(1)),
  };
}

export function describeSchedule(session) {
  const date = describeSessionDate(toInstant(session.scheduledAt).toISOString());
  return { ...date, dayNumber: Number(date.day), weekdayLabel: `${date.weekdayShort} ${Number(date.day)} ${date.monthShort}` };
}
