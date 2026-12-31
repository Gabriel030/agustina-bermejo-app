import { appPath } from '@/lib/appPaths';
import { TERM_TYPE_LABELS } from '@/features/academic-structure';

const WINDOW_DAYS = 30;
const MAX_EVENTS = 5;
const CLASS_WINDOW_DAYS = 7;
const MAX_CLASS_EVENTS = 3;
const WEEKDAYS = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];

const DESTINATIONS_BY_ROLE = {
  preceptor: { exam: 'mesas-de-examen', enrollment: 'mesas-de-examen', start: 'periodos' },
  docente: { exam: 'mesas-de-examen', class: 'tomar-asistencia' },
  director: { exam: 'mesas-de-examen', enrollment: 'mesas-de-examen', close: 'cierres-de-comision', start: 'periodos' },
  administrativo: { exam: 'mesas-de-examen', holiday: 'feriados', enrollment: 'mesas-de-examen', close: 'cierres-de-comision', start: 'periodos' },
  subdirector: { exam: 'mesas-de-examen', holiday: 'feriados', enrollment: 'mesas-de-examen', close: 'cierres-de-comision', start: 'periodos' },
};

function dayKey(date) {
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}

function dateOnly(value) {
  return value.slice(0, 10);
}

function destinationOf(role, type) {
  const slug = DESTINATIONS_BY_ROLE[role]?.[type];
  return slug ? appPath(role, slug) : null;
}

function examEvents(boards) {
  return boards.map((board) => ({
    id: `exam-${board.id}`,
    type: 'exam',
    date: dateOnly(board.examDate),
    title: board.subjectName,
  }));
}

function holidayEvents(holidays) {
  return holidays.map((holiday) => ({
    id: `holiday-${holiday.id}`,
    type: 'holiday',
    date: holiday.date,
    title: holiday.name,
  }));
}

function termEvents(terms) {
  return terms.flatMap((term) => {
    const label = TERM_TYPE_LABELS[term.type] ?? 'Período';
    return [
      { id: `term-start-${term.id}`, type: 'start', date: dateOnly(term.startDate), title: label },
      { id: `term-end-${term.id}`, type: 'close', date: dateOnly(term.endDate), title: label },
      { id: `enrollment-start-${term.id}`, type: 'enrollment', date: dateOnly(term.enrollmentStart), title: `Abre inscripción · ${label}` },
      { id: `enrollment-end-${term.id}`, type: 'enrollment', date: dateOnly(term.enrollmentEnd), title: `Cierra inscripción · ${label}` },
    ];
  });
}

function clockOf(now) {
  return `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
}

function classEvents(sections, holidayDates, now) {
  const events = [];
  for (let offset = 0; offset < CLASS_WINDOW_DAYS; offset += 1) {
    const day = new Date(now.getFullYear(), now.getMonth(), now.getDate() + offset);
    const date = dayKey(day);
    const weekday = WEEKDAYS[day.getDay()];
    if (!holidayDates.has(date)) {
      sections
        .filter((section) => !section.closed && (!section.termEndDate || dateOnly(section.termEndDate) >= date))
        .forEach((section) => {
          (section.slots ?? [])
            .filter((slot) => slot.dayOfWeek === weekday && (offset > 0 || slot.endTime.slice(0, 5) > clockOf(now)))
            .forEach((slot) => {
              events.push({
                id: `class-${section.id}-${date}-${slot.startTime}`,
                type: 'class',
                date,
                title: section.subjectName,
                subtitle: `${slot.startTime.slice(0, 5)} · ${section.sectionName}`,
                startTime: slot.startTime,
              });
            });
        });
    }
  }
  return events.sort((a, b) => a.date.localeCompare(b.date) || a.startTime.localeCompare(b.startTime)).slice(0, MAX_CLASS_EVENTS);
}

export function upcomingWindow(now = new Date()) {
  const from = dayKey(now);
  const to = dayKey(new Date(now.getFullYear(), now.getMonth(), now.getDate() + WINDOW_DAYS));
  return { from, to };
}

export function upcomingEvents({ boards = [], holidays = [], terms = [], sections = [], role }, now = new Date()) {
  const { from, to } = upcomingWindow(now);
  const holidayDates = new Set(holidays.map((holiday) => holiday.date));
  return [...examEvents(boards), ...holidayEvents(holidays), ...termEvents(terms), ...classEvents(sections, holidayDates, now)]
    .filter((event) => event.date >= from && event.date <= to)
    .sort((a, b) => a.date.localeCompare(b.date) || a.type.localeCompare(b.type) || a.title.localeCompare(b.title) || a.id.localeCompare(b.id))
    .slice(0, MAX_EVENTS)
    .map((event) => ({ ...event, to: destinationOf(role, event.type) }));
}
