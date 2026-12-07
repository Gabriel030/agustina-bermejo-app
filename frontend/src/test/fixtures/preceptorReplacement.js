import { todayIso } from '@/features/academic-structure/lib/preceptorReplacement';

export function isoDaysFromToday(days) {
  const date = new Date();
  date.setDate(date.getDate() + days);
  return todayIso(date);
}

const idsOf = (summaries) => summaries.map((summary) => summary.id);

const DEFAULT_SUBJECT_SECTIONS = [{ id: 101, name: 'Matemática I · Comisión A', context: 'Ingeniería · 1.º año' }];

export const PRECEPTOR_NAMES = {
  31: 'Marcela Quiroga',
  32: 'Julián Ferreyra',
  33: 'Sofía Paredes',
  34: 'Tomás Aguirre',
  35: 'Lucía Benítez',
  36: 'Nicolás Ramos',
};

export function replacementCoverage(extra = {}) {
  const subjectSections = extra.subjectSections ?? DEFAULT_SUBJECT_SECTIONS;
  const courseSections = extra.courseSections ?? [];
  const programCohorts = extra.programCohorts ?? [];
  return {
    id: 1,
    holderPersonId: 10,
    holderName: 'Jorge Luna',
    replacementPersonId: 20,
    replacementName: 'Lucía Benítez',
    startsOn: isoDaysFromToday(-5),
    endsOn: isoDaysFromToday(30),
    phase: 'CURRENT',
    createdAt: '2026-12-01T10:00:00Z',
    createdBy: 1,
    ...extra,
    subjectSections,
    courseSections,
    programCohorts,
    subjectSectionIds: idsOf(subjectSections),
    courseSectionIds: idsOf(courseSections),
    programCohortIds: idsOf(programCohorts),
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
    subjectSections: [
      { id: 102, name: 'Historia Argentina · Comisión B', context: 'Profesorado · 2.º año' },
      { id: 103, name: 'Historia Argentina · Comisión C', context: 'Profesorado · 2.º año' },
    ],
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
    courseSections: [{ id: 201, name: 'Taller de lectura · Turno tarde' }],
    programCohorts: [{ id: 301, name: 'Cohorte 2026 · Tecnicatura' }],
    startsOn: isoDaysFromToday(-30),
    endsOn: isoDaysFromToday(20),
    phase: 'ENDED_EARLY',
    closedAt: '2026-11-20T09:00:00Z',
  }),
];

export const HOLDER_ASSIGNMENTS = {
  subjectSections: [
    { id: 101, name: 'Matemática I · Comisión A', context: 'Ingeniería · 1.º año' },
    { id: 102, name: 'Matemática II · Comisión B', context: 'Ingeniería · 2.º año' },
  ],
  courseSections: [{ id: 201, name: 'Taller de lectura · Turno tarde' }],
  programCohorts: [{ id: 301, name: 'Cohorte 2026 · Tecnicatura' }],
};

export const EMPTY_HOLDER_ASSIGNMENTS = { subjectSections: [], courseSections: [], programCohorts: [] };

export function replacementCoverageFromRequest(request, id = 5) {
  const subjectSections = (request.subjectSectionIds ?? []).map((sectionId) => ({ id: sectionId, name: `Comisión ${sectionId}` }));
  const courseSections = (request.courseSectionIds ?? []).map((sectionId) => ({ id: sectionId, name: `Curso ${sectionId}` }));
  const programCohorts = (request.programCohortIds ?? []).map((cohortId) => ({ id: cohortId, name: `Cohorte ${cohortId}` }));
  return replacementCoverage({
    id,
    holderPersonId: request.holderPersonId,
    holderName: PRECEPTOR_NAMES[request.holderPersonId] ?? 'Titular',
    replacementPersonId: request.replacementPersonId,
    replacementName: PRECEPTOR_NAMES[request.replacementPersonId] ?? 'Reemplazante',
    startsOn: request.startsOn,
    endsOn: request.endsOn,
    phase: 'UPCOMING',
    subjectSections,
    courseSections,
    programCohorts,
  });
}
