import { upcomingWindow } from '@/features/workspace/lib/upcomingEvents';

export const STUDENT_UPCOMING_WINDOW_DAYS = 14;
const CALENDAR_DESTINATION = '/alumno/calendario';

const EVENT_TYPE_BY_CALENDAR_TYPE = {
  CLASS: 'class',
  HOLIDAY: 'holiday',
  EXAM_BOARD: 'exam',
  DUE_DATE: 'due',
  ASSIGNMENT: 'assignment',
  EVALUATION: 'evaluation',
};

function hasEnded(event, now) {
  const closing = event.endTime ?? event.startTime;
  if (!closing || event.date !== upcomingWindow(now).from) return false;
  const current = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
  return closing.slice(0, 5) < current;
}

function subtitleOf(event) {
  const subject = event.type === 'EVALUATION' ? event.subjectName : null;
  return [subject, event.startTime?.slice(0, 5), event.place].filter(Boolean).join(' · ') || null;
}

export function studentUpcomingRange(now = new Date()) {
  const { from } = upcomingWindow(now);
  const limit = new Date(now.getFullYear(), now.getMonth(), now.getDate() + STUDENT_UPCOMING_WINDOW_DAYS);
  const to = `${limit.getFullYear()}-${String(limit.getMonth() + 1).padStart(2, '0')}-${String(limit.getDate()).padStart(2, '0')}`;
  return { from, to };
}

export function studentUpcomingEvents(calendarEvents, now = new Date()) {
  const { from, to } = studentUpcomingRange(now);
  return calendarEvents
    .filter((event) => event.status !== 'CANCELED' && event.date >= from && event.date <= to && EVENT_TYPE_BY_CALENDAR_TYPE[event.type] && !hasEnded(event, now))
    .sort((a, b) => a.date.localeCompare(b.date) || (a.startTime ?? '').localeCompare(b.startTime ?? '') || a.id.localeCompare(b.id))
    .map((event) => ({
      id: event.id,
      type: EVENT_TYPE_BY_CALENDAR_TYPE[event.type],
      date: event.date,
      title: event.title,
      subtitle: subtitleOf(event),
      to: CALENDAR_DESTINATION,
    }));
}
