import { todayIso } from '@/features/academic-structure/lib/preceptorReplacement';

export function isoDaysFromToday(days) {
  const date = new Date();
  date.setDate(date.getDate() + days);
  return todayIso(date);
}

export function replacementCoverage(extra = {}) {
  return {
    id: 1,
    holderPersonId: 10,
    holderName: 'Jorge Luna',
    replacementPersonId: 20,
    replacementName: 'Lucía Benítez',
    subjectSectionIds: [101],
    courseSectionIds: [],
    programCohortIds: [],
    startsOn: isoDaysFromToday(-5),
    endsOn: isoDaysFromToday(30),
    phase: 'CURRENT',
    createdAt: '2026-12-01T10:00:00Z',
    createdBy: 1,
    ...extra,
  };
}

export const REPLACEMENT_COVERAGES = [
  replacementCoverage({ id: 1, holderName: 'Jorge Luna', replacementName: 'Lucía Benítez', phase: 'CURRENT' }),
  replacementCoverage({
    id: 2,
    holderPersonId: 11,
    holderName: 'Verónica Campos',
    replacementPersonId: 21,
    replacementName: 'Ricardo Ortiz',
    subjectSectionIds: [102, 103],
    startsOn: isoDaysFromToday(4),
    endsOn: isoDaysFromToday(40),
    phase: 'UPCOMING',
  }),
  replacementCoverage({
    id: 3,
    holderPersonId: 12,
    holderName: 'Tomás Rivas',
    replacementPersonId: 22,
    replacementName: 'Diego Paz',
    startsOn: isoDaysFromToday(-40),
    endsOn: isoDaysFromToday(-10),
    phase: 'EXPIRED',
  }),
  replacementCoverage({
    id: 4,
    holderPersonId: 13,
    holderName: 'Marcela Ferrari',
    replacementPersonId: 23,
    replacementName: 'Gabriela Soto',
    startsOn: isoDaysFromToday(-30),
    endsOn: isoDaysFromToday(20),
    phase: 'ENDED_EARLY',
    closedAt: '2026-11-20T09:00:00Z',
  }),
];
