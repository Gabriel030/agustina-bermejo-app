import { describe, expect, it } from 'vitest';
import { roleLabel } from '@/lib/activeRole';
import effective from '../../../../../backend/src/test/resources/security/role-effective-permissions.json';
import { SETUP_STEPS, autoOpensPrimerosPasos, canSeePrimerosPasos, isOwnStep, stepsFor } from './setupSteps';

const ROLES = ['DIRECTOR', 'SUBDIRECTOR', 'ADMINISTRATIVO', 'PRECEPTOR', 'DOCENTE', 'ALUMNO', 'PLATFORM_ADMIN'];
const codesOf = (role) => new Set(effective[role]);
const rolesWhere = (predicate) => ROLES.filter((role) => predicate(codesOf(role))).sort();
const sorted = (roles) => [...roles].sort();

const PREVIOUS_OWNERS = {
  team: ['DIRECTOR'],
  holidays: ['DIRECTOR', 'ADMINISTRATIVO', 'SUBDIRECTOR'],
  subjects: ['ADMINISTRATIVO', 'SUBDIRECTOR'],
  program: ['DIRECTOR', 'ADMINISTRATIVO', 'SUBDIRECTOR'],
  plan: ['ADMINISTRATIVO', 'SUBDIRECTOR'],
  people: ['DIRECTOR', 'ADMINISTRATIVO', 'SUBDIRECTOR'],
  term: ['PRECEPTOR', 'DIRECTOR', 'ADMINISTRATIVO', 'SUBDIRECTOR'],
  rooms: ['PRECEPTOR', 'DIRECTOR', 'ADMINISTRATIVO'],
  cohort: ['ADMINISTRATIVO', 'SUBDIRECTOR'],
  cycle: ['PRECEPTOR'],
  approve: ['DIRECTOR'],
  eval: ['DIRECTOR'],
  prec: ['DIRECTOR', 'ADMINISTRATIVO'],
  open: ['ADMINISTRATIVO', 'SUBDIRECTOR'],
  import: ['DIRECTOR'],
};

describe('setupSteps by permission', () => {
  it.each(SETUP_STEPS.map((step) => [step.id, step]))('keeps the seeded owners of %s', (id, step) => {
    expect(rolesWhere((codes) => isOwnStep(step, codes))).toEqual(sorted(PREVIOUS_OWNERS[id]));
    expect(sorted(step.owners.split(', '))).toEqual(sorted(PREVIOUS_OWNERS[id].map(roleLabel)));
  });

  it('keeps who is guided and who gets the dialog opened', () => {
    expect(rolesWhere(canSeePrimerosPasos)).toEqual(sorted(['DIRECTOR', 'SUBDIRECTOR', 'ADMINISTRATIVO', 'PRECEPTOR']));
    expect(rolesWhere(autoOpensPrimerosPasos)).toEqual(sorted(['DIRECTOR', 'SUBDIRECTOR', 'ADMINISTRATIVO']));
  });

  it('gives a new role only the steps its permissions cover', () => {
    const codes = new Set(['academicstructure.manage_holidays']);
    expect(stepsFor(codes, { onlyMine: true }).map((step) => step.id)).toEqual(['holidays']);
    expect(canSeePrimerosPasos(codes)).toBe(false);
  });
});
