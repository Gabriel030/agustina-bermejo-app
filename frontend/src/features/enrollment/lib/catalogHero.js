import { daysUntilIsoDate, formatDayMonth } from '@/features/enrollment/lib/catalogOffering';
import { isSessionFull } from '@/features/enrollment/lib/informativeSessions';

export const HERO_CLOSING_SOON_DAYS = 14;
export const HERO_NEW_PROGRAM_DAYS = 7;
export const HERO_MAX_DEADLINES = 2;
export const HERO_MAX_SLIDES = 4;

const DAY_MS = 86400000;

function nearestAdmissionEnd(cohorts, todayIso) {
  const endings = (cohorts ?? [])
    .filter((cohort) => cohort.admissionOpen && cohort.admissionEnd)
    .map((cohort) => cohort.admissionEnd)
    .filter((end) => {
      const days = daysUntilIsoDate(end, todayIso);
      return days >= 0 && days <= HERO_CLOSING_SOON_DAYS;
    })
    .sort();
  return endings[0] ?? null;
}

export function describeDaysLeft(days) {
  if (days === 0) return 'Cierra hoy';
  return days === 1 ? 'Falta 1 día' : `Faltan ${days} días`;
}

export function describePublishedAge(days) {
  if (days === 0) return 'Publicada hoy';
  return days === 1 ? 'Publicada hace 1 día' : `Publicada hace ${days} días`;
}

function deadlineSlides(programs, cohortsByProgram, todayIso) {
  return programs
    .map((program) => {
      const end = nearestAdmissionEnd(cohortsByProgram[program.id]?.cohorts, todayIso);
      return end ? { program, end, days: daysUntilIsoDate(end, todayIso) } : null;
    })
    .filter(Boolean)
    .sort((a, b) => a.days - b.days || a.program.name.localeCompare(b.program.name, 'es'))
    .slice(0, HERO_MAX_DEADLINES)
    .map(({ program, end, days }) => ({
      key: `deadline-${program.id}`,
      kind: 'deadline',
      program,
      dateLabel: formatDayMonth(end),
      daysLabel: describeDaysLeft(days),
    }));
}

function newProgramSlide(programs, takenIds, now) {
  const candidates = programs
    .filter((program) => !takenIds.has(program.id) && program.catalogPublishedAt)
    .map((program) => ({ program, published: new Date(program.catalogPublishedAt) }))
    .filter(({ published }) => published <= now && now - published <= HERO_NEW_PROGRAM_DAYS * DAY_MS)
    .sort((a, b) => b.published - a.published);
  if (candidates.length === 0) return [];
  const { program, published } = candidates[0];
  return [
    {
      key: `new-${program.id}`,
      kind: 'new',
      program,
      ageLabel: describePublishedAge(Math.floor((now - published) / DAY_MS)),
    },
  ];
}

function sessionSlide(session) {
  if (!session) return [];
  return [
    {
      key: `session-${session.id}`,
      kind: 'session',
      session,
      full: isSessionFull(session) && !session.registeredByMe,
    },
  ];
}

export function buildHeroSlides({ programs, cohortsByProgram, session, now, todayIso }) {
  const deadlines = deadlineSlides(programs, cohortsByProgram, todayIso);
  const takenIds = new Set(deadlines.map((slide) => slide.program.id));
  return [...deadlines, ...sessionSlide(session), ...newProgramSlide(programs, takenIds, now)].slice(0, HERO_MAX_SLIDES);
}
