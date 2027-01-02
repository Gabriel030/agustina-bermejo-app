import { describe, expect, it } from 'vitest';
import effectivePermissions from '../../../backend/src/test/resources/security/role-effective-permissions.json';
import { ROLE_ACTIONS, canDoAction } from '@/lib/actionAccess';

const OFFICE = ['administrativo', 'director', 'subdirector'];

const ROLES_BEFORE = {
  openCourse: ['director', 'preceptor', 'subdirector'],
  managePreceptors: OFFICE,
  recordTeacherAttendance: ['preceptor'],
  editProgramSheet: ['director'],
  openSubjectProgram: OFFICE,
  openSubjectRules: ['director', 'subdirector'],
  changeGradeCircuit: ['director', 'subdirector'],
  issueExamCertificates: ['administrativo', 'director', 'docente', 'subdirector'],
  requestCertificateException: ['administrativo'],
  decideCertificateException: ['director'],
  openApplicantFinances: ['administrativo', 'subdirector'],
  openStudentRecord: ['administrativo', 'director', 'preceptor', 'subdirector'],
  openStudentBillingTrail: OFFICE,
  openStaffRecord: OFFICE,
};

const CURRENT_ROLES = Object.keys(effectivePermissions).map((role) => role.toLowerCase());

const codesOfRole = (role) => new Set(effectivePermissions[role.toUpperCase()]);

describe('action access', () => {
  it('covers every action and the seven current roles', () => {
    expect(Object.keys(ROLES_BEFORE).sort()).toEqual(Object.keys(ROLE_ACTIONS).sort());
    expect(CURRENT_ROLES).toHaveLength(7);
  });

  it.each(Object.keys(ROLES_BEFORE))('keeps the same current roles for %s', (action) => {
    const allowed = CURRENT_ROLES.filter((role) => canDoAction(action, role, codesOfRole(role)));

    expect(allowed.sort()).toEqual([...ROLES_BEFORE[action]].sort());
  });

  it.each(Object.keys(ROLES_BEFORE))('keeps %s closed to the other current roles even when a person holds the permission', (action) => {
    const { permission } = ROLE_ACTIONS[action];
    const allowed = CURRENT_ROLES.filter((role) => canDoAction(action, role, new Set([permission])));

    expect(allowed.sort()).toEqual([...ROLES_BEFORE[action]].sort());
  });

  it.each(Object.keys(ROLE_ACTIONS))('lets a new role do %s only with its permission', (action) => {
    const { permission } = ROLE_ACTIONS[action];

    expect(canDoAction(action, 'tesoreria', new Set([permission]))).toBe(true);
    expect(canDoAction(action, 'tesoreria', new Set())).toBe(false);
    expect(canDoAction(action, 'tesoreria', undefined)).toBe(false);
  });
});
