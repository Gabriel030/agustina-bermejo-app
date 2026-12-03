import { describe, expect, it } from 'vitest';
import {
  buildHeroSlides,
  describeDaysLeft,
  describePublishedAge,
  HERO_MAX_SLIDES,
} from '@/features/enrollment/lib/catalogHero';

const NOW = new Date('2026-11-05T15:00:00Z');
const TODAY = '2026-11-05';

const program = (id, overrides = {}) => ({ id, name: `Carrera ${id}`, kind: 'program', catalogPublishedAt: null, ...overrides });
const openCohort = (admissionEnd) => ({ admissionOpen: true, admissionEnd });
const cohortsFor = (byId) => Object.fromEntries(Object.entries(byId).map(([id, cohorts]) => [id, { isLoading: false, cohorts }]));
const session = (overrides = {}) => ({ id: 9, capacity: 10, registrationCount: 3, registeredByMe: false, ...overrides });

function build(input) {
  return buildHeroSlides({ programs: [], cohortsByProgram: {}, session: null, now: NOW, todayIso: TODAY, ...input });
}

const kinds = (slides) => slides.map((slide) => `${slide.kind}:${slide.program?.id ?? slide.session?.id}`);

describe('buildHeroSlides', () => {
  it('creates a deadline slide for an open cohort closing within 14 days and not for 15', () => {
    const slides = build({
      programs: [program(1), program(2)],
      cohortsByProgram: cohortsFor({ 1: [openCohort('2026-11-19')], 2: [openCohort('2026-11-20')] }),
    });

    expect(kinds(slides)).toEqual(['deadline:1']);
    expect(slides[0]).toMatchObject({ dateLabel: '19/11', daysLabel: 'Faltan 14 días' });
  });

  it('ignores closed cohorts, past closing dates and cohorts without an end date', () => {
    const slides = build({
      programs: [program(1), program(2), program(3)],
      cohortsByProgram: cohortsFor({
        1: [{ admissionOpen: false, admissionEnd: '2026-11-10' }],
        2: [openCohort('2026-11-04')],
        3: [{ admissionOpen: true, admissionEnd: null }],
      }),
    });

    expect(slides).toEqual([]);
  });

  it('keeps the two closest deadlines, the closest first', () => {
    const slides = build({
      programs: [program(1), program(2), program(3)],
      cohortsByProgram: cohortsFor({ 1: [openCohort('2026-11-15')], 2: [openCohort('2026-11-08')], 3: [openCohort('2026-11-10')] }),
    });

    expect(kinds(slides)).toEqual(['deadline:2', 'deadline:3']);
  });

  it('uses the nearest closing cohort of a program', () => {
    const slides = build({
      programs: [program(1)],
      cohortsByProgram: cohortsFor({ 1: [openCohort('2026-11-18'), openCohort('2026-11-06')] }),
    });

    expect(slides[0]).toMatchObject({ dateLabel: '06/11', daysLabel: 'Falta 1 día' });
  });

  it('skips a program whose cohorts failed to load', () => {
    const slides = build({
      programs: [program(1)],
      cohortsByProgram: { 1: { isLoading: false, cohorts: null } },
    });

    expect(slides).toEqual([]);
  });

  it('creates a new career slide for the last 7 days only, with the newest first', () => {
    const slides = build({
      programs: [
        program(1, { catalogPublishedAt: '2026-10-29T15:00:00Z' }),
        program(2, { catalogPublishedAt: '2026-10-28T14:59:00Z' }),
        program(3, { catalogPublishedAt: '2026-11-03T15:00:00Z' }),
        program(4, { catalogPublishedAt: '2026-11-06T15:00:00Z' }),
      ],
    });

    expect(kinds(slides)).toEqual(['new:3']);
    expect(slides[0].ageLabel).toBe('Publicada hace 2 días');
  });

  it('shows only the deadline slide when a career is new and closes soon', () => {
    const slides = build({
      programs: [program(1, { catalogPublishedAt: '2026-11-04T15:00:00Z' })],
      cohortsByProgram: cohortsFor({ 1: [openCohort('2026-11-10')] }),
    });

    expect(kinds(slides)).toEqual(['deadline:1']);
  });

  it('still shows a new career that closes soon when its deadline did not make the cut', () => {
    const slides = build({
      programs: [
        program(1),
        program(2),
        program(3, { catalogPublishedAt: '2026-11-04T15:00:00Z' }),
      ],
      cohortsByProgram: cohortsFor({ 1: [openCohort('2026-11-06')], 2: [openCohort('2026-11-07')], 3: [openCohort('2026-11-12')] }),
    });

    expect(kinds(slides)).toEqual(['deadline:1', 'deadline:2', 'new:3']);
  });

  it('orders deadlines, then the session, then the new career, and never goes over four', () => {
    const slides = build({
      programs: [program(1), program(2), program(3), program(4, { catalogPublishedAt: '2026-11-04T15:00:00Z' })],
      cohortsByProgram: cohortsFor({ 1: [openCohort('2026-11-06')], 2: [openCohort('2026-11-07')], 3: [openCohort('2026-11-08')] }),
      session: session(),
    });

    expect(kinds(slides)).toEqual(['deadline:1', 'deadline:2', 'session:9', 'new:4']);
    expect(slides.length).toBeLessThanOrEqual(HERO_MAX_SLIDES);
  });

  it('always keeps the session even with no other slide', () => {
    expect(kinds(build({ session: session() }))).toEqual(['session:9']);
  });

  it.each([
    ['has seats', session(), false],
    ['is full', session({ capacity: 3, registrationCount: 3 }), true],
    ['is full but already booked by me', session({ capacity: 3, registrationCount: 3, registeredByMe: true }), false],
    ['has no capacity limit', session({ capacity: null }), false],
  ])('marks the session full only when it %s', (_label, input, full) => {
    expect(build({ session: input })[0].full).toBe(full);
  });
});

describe('hero labels', () => {
  it.each([
    [0, 'Cierra hoy'],
    [1, 'Falta 1 día'],
    [10, 'Faltan 10 días'],
  ])('describes %i days left as %s', (days, label) => {
    expect(describeDaysLeft(days)).toBe(label);
  });

  it.each([
    [0, 'Publicada hoy'],
    [1, 'Publicada hace 1 día'],
    [4, 'Publicada hace 4 días'],
  ])('describes a publication age of %i days as %s', (days, label) => {
    expect(describePublishedAge(days)).toBe(label);
  });
});
