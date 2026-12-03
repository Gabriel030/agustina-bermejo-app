import { describe, expect, it } from 'vitest';
import { curriculumPlanFixture } from '@/test/fixtures/curriculumPlans';
import {
  buildActivationRows,
  buildExpirationRows,
  canEditSubjects,
  classifyPlanFailure,
  currentPlanOf,
  defaultPlanOf,
  hasOtherOpenPlan,
  dayBefore,
  derivePlanStatus,
  validateActivationDates,
  validateExpirationDates,
} from './curriculumPlans';

const TODAY = '2026-12-03';

describe('curriculum plan rules', () => {
  it('derives Programada for an active version that starts in the future', () => {
    const scheduled = curriculumPlanFixture({ status: 'ACTIVE', validFrom: '2027-03-01' });

    expect(derivePlanStatus(scheduled, TODAY)).toMatchObject({ key: 'SCHEDULED', label: 'Programada' });
  });

  it('derives Vigente for an active version that already started and Vencida for an expired one', () => {
    expect(derivePlanStatus(curriculumPlanFixture({ validFrom: '2026-12-03' }), TODAY).label).toBe('Vigente');
    expect(derivePlanStatus(curriculumPlanFixture({ status: 'EXPIRED' }), TODAY).label).toBe('Vencida');
    expect(derivePlanStatus(curriculumPlanFixture({ status: 'DRAFT' }), TODAY).label).toBe('Borrador');
  });

  it('picks the started active version as the current plan, not the scheduled one', () => {
    const started = curriculumPlanFixture({ id: 1, versionNumber: 1 });
    const scheduled = curriculumPlanFixture({ id: 2, versionNumber: 2, validFrom: '2027-03-01' });

    expect(currentPlanOf([started, scheduled], TODAY).id).toBe(1);
  });

  it('only lets drafts and unlocked active versions be edited', () => {
    expect(canEditSubjects(curriculumPlanFixture({ status: 'DRAFT' }))).toBe(true);
    expect(canEditSubjects(curriculumPlanFixture({ status: 'ACTIVE', locked: false }))).toBe(true);
    expect(canEditSubjects(curriculumPlanFixture({ status: 'ACTIVE', locked: true }))).toBe(false);
    expect(canEditSubjects(curriculumPlanFixture({ status: 'EXPIRED' }))).toBe(false);
  });

  it('proposes the day before the new start as the previous expiry', () => {
    expect(dayBefore('2027-03-01')).toBe('2027-02-28');
    expect(dayBefore('2028-03-01')).toBe('2028-02-29');
  });

  it('rejects a previous expiry on or after the new start and before the previous start', () => {
    const plan = curriculumPlanFixture({ status: 'DRAFT', validFrom: '2027-03-01' });
    const previous = curriculumPlanFixture({ validFrom: '2023-03-01' });

    expect(validateActivationDates({ plan, previous, previousExpiresOn: '2027-03-01' })).toMatch(/anterior al inicio de la nueva/);
    expect(validateActivationDates({ plan, previous, previousExpiresOn: '2022-01-01' })).toMatch(/No puede ser anterior/);
    expect(validateActivationDates({ plan, previous, previousExpiresOn: '2027-02-28' })).toBeNull();
    expect(validateActivationDates({ plan, previous: null, previousExpiresOn: '' })).toBeNull();
  });

  it('requires an expiry date that is today or later when expiring', () => {
    const plan = curriculumPlanFixture();

    expect(validateExpirationDates({ plan, expiresOn: '', today: TODAY })).toMatch(/Indicá/);
    expect(validateExpirationDates({ plan, expiresOn: '2026-12-02', today: TODAY })).toMatch(/hoy o una fecha futura/);
    expect(validateExpirationDates({ plan, expiresOn: TODAY, today: TODAY })).toBeNull();
  });

  it('flags a gap in admissions when the previous version expires before the day prior to the new start', () => {
    const plan = curriculumPlanFixture({ id: 3, versionNumber: 3, status: 'DRAFT', validFrom: '2027-03-01' });
    const previous = curriculumPlanFixture({ enrolledStudentCount: 124 });

    const rows = buildActivationRows({ plan, previous, previousExpiresOn: '2027-01-31', previousGraduationDeadline: '', today: TODAY });

    expect(rows.find((row) => row.key === 'gap')).toMatchObject({ difference: 'Hay hueco', unchanged: false });
    expect(rows.find((row) => row.key === 'status').next).toBe('Programada, desde el 01/03/2027');
  });

  it('reports no gap and no previous rows when activating the first version', () => {
    const plan = curriculumPlanFixture({ status: 'DRAFT', validFrom: '2027-03-01' });
    const previous = curriculumPlanFixture();

    const withPrevious = buildActivationRows({ plan, previous, previousExpiresOn: '2027-02-28', previousGraduationDeadline: '', today: TODAY });
    const withoutPrevious = buildActivationRows({ plan, previous: null, previousExpiresOn: '', previousGraduationDeadline: '', today: TODAY });

    expect(withPrevious.find((row) => row.key === 'gap').difference).toBe('Sin hueco');
    expect(withoutPrevious.map((row) => row.key)).toEqual(['status', 'cohorts']);
  });

  it('warns that new cohorts are left without a plan when expiring the only current version', () => {
    const plan = curriculumPlanFixture({ enrolledStudentCount: 5 });

    const rows = buildExpirationRows({ plan, expiresOn: TODAY, graduationDeadline: '', hasOtherCurrent: false, today: TODAY });

    expect(rows.find((row) => row.key === 'cohorts').difference).toBe('Queda sin plan');
    expect(rows.find((row) => row.key === 'status').difference).toBe('Vence hoy');
  });

  it('classifies 403 as forbidden and a transition conflict as stale', () => {
    expect(classifyPlanFailure({ status: 403 }, 'x').kind).toBe('forbidden');
    expect(classifyPlanFailure({ status: 409, code: 'INVALID_CURRICULUM_PLAN_TRANSITION' }, 'x').kind).toBe('stale');
    expect(classifyPlanFailure({ status: 409, code: 'CURRICULUM_PLAN_WITHOUT_SUBJECTS' }, 'sin materias')).toEqual({ kind: 'other', message: 'sin materias' });
  });

  it('shows Vence el dd/mm for an expired version whose expiry is today or later, and Vencida once it passed', () => {
    const expiring = curriculumPlanFixture({ status: 'EXPIRED', validUntil: '2027-02-28' });
    const lastDay = curriculumPlanFixture({ status: 'EXPIRED', validUntil: TODAY });
    const past = curriculumPlanFixture({ status: 'EXPIRED', validUntil: '2026-12-02' });

    expect(derivePlanStatus(expiring, TODAY)).toMatchObject({ key: 'EXPIRING', label: 'Vence el 28/02' });
    expect(derivePlanStatus(lastDay, TODAY).key).toBe('EXPIRING');
    expect(derivePlanStatus(past, TODAY)).toMatchObject({ key: 'EXPIRED', label: 'Vencida' });
  });

  it('treats an expired version still open today as the current plan, like the backend', () => {
    const expiring = curriculumPlanFixture({ id: 1, versionNumber: 1, status: 'EXPIRED', validUntil: '2027-02-28' });
    const scheduled = curriculumPlanFixture({ id: 2, versionNumber: 2, validFrom: '2027-03-01' });

    expect(currentPlanOf([expiring, scheduled], TODAY).id).toBe(1);
  });

  it('falls back to the latest started non-draft version when none is open today', () => {
    const older = curriculumPlanFixture({ id: 1, versionNumber: 1, status: 'EXPIRED', validUntil: '2023-02-28' });
    const newer = curriculumPlanFixture({ id: 2, versionNumber: 2, status: 'EXPIRED', validFrom: '2023-03-01', validUntil: '2026-06-30' });
    const draft = curriculumPlanFixture({ id: 3, versionNumber: 3, status: 'DRAFT', validFrom: '2027-03-01' });

    expect(currentPlanOf([older, newer, draft], TODAY).id).toBe(2);
    expect(defaultPlanOf([draft], TODAY).id).toBe(3);
  });

  it('counts an expired version that is still open as another open plan when expiring', () => {
    const plan = curriculumPlanFixture({ id: 1 });
    const expiring = curriculumPlanFixture({ id: 2, status: 'EXPIRED', validUntil: '2027-02-28' });

    expect(hasOtherOpenPlan([plan, expiring], plan, TODAY)).toBe(true);
    expect(hasOtherOpenPlan([plan, expiring], plan, '2027-03-05')).toBe(false);
  });
});
