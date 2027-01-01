import { describe, expect, it } from 'vitest';
import effective from '../../../backend/src/test/resources/security/role-effective-permissions.json';
import parity from '@/routes/menuParity.fixture.json';
import { ROLE_ROUTES, foreignStaffRoutesFor } from '@/routes/featureRoutes';
import { grantableMenuItemsFor, groupMenuItems } from '@/routes/roleMenu';
import { visibleMenuItems } from '@/routes/menuAccess';
import { isScreenGranted } from '@/routes/permissionGating';
import { isCrmPath } from '@/routes/moduleGating';
import { HELD_STAFF_SCREENS } from '@/routes/staffScreenHolds';
import { STAFF_ROLE_BASES } from '@/lib/appPaths';

const seeded = effective.roles ?? effective;
const seededFor = (role) => new Set(seeded[role.toUpperCase()]);
const PATHS = [...new Set(ROLE_ROUTES.map((route) => route.path))];
const foreignPaths = (role) => PATHS.filter((path) => foreignStaffRoutesFor(role, path).length > 0);
const destinations = (role, codes) => visibleMenuItems(role, grantableMenuItemsFor(role), { permissionCodes: codes }).map((item) => item.to);

describe('staff screens mounted by permission', () => {
  it.each(STAFF_ROLE_BASES)('given the seeded grid, when %s resolves screens outside its role, then none opens', (role) => {
    expect(foreignPaths(role).filter((path) => isScreenGranted(role, path, seededFor(role)))).toEqual([]);
  });

  it.each(STAFF_ROLE_BASES)('given the seeded grid, when %s builds its menu, then it matches the previous menu', (role) => {
    expect(destinations(role, seededFor(role)).sort()).toEqual([...parity[role]].sort());
  });

  it.each(STAFF_ROLE_BASES)('given the held screens of %s, when compared with the seeded grid, then each hold is needed', (role) => {
    const codes = seededFor(role);
    const needed = Object.fromEntries(
      foreignPaths(role)
        .map((path) => [
          path,
          [...new Set(foreignStaffRoutesFor(role, path).flatMap((route) => route.anyOf ?? [route.permission]))].filter((code) => codes.has(code)),
        ])
        .filter(([, held]) => held.length > 0),
    );
    const sorted = (map) => Object.fromEntries(Object.entries(map).map(([path, held]) => [path, [...held].sort()]));
    expect(sorted(HELD_STAFF_SCREENS[role])).toEqual(sorted(needed));
  });

  it('given an extra permission, when the role lacks the screen, then the screen and its menu entry appear', () => {
    const codes = new Set([...seededFor('docente'), 'identity.read_students']);
    const required = foreignStaffRoutesFor('docente', 'alumnos').map((route) => route.permission);
    required.forEach((code) => codes.add(code));

    expect(isScreenGranted('docente', 'alumnos', codes)).toBe(true);
    expect(destinations('docente', codes)).toContain('/alumnos');
  });

  it('given a screen with a menu permission, when only the screen permission is extended, then the menu entry stays hidden', () => {
    const codes = new Set(['academicstructure.manage_preceptor_coverage']);

    expect(isScreenGranted('preceptor', 'preceptores', codes)).toBe(true);
    expect(destinations('preceptor', codes)).not.toContain('/preceptores');
    expect(destinations('preceptor', new Set([...codes, 'menu.show_preceptor_coverage']))).toContain('/preceptores');
  });

  it('given a held screen with several permissions, when another of them is granted, then it opens', () => {
    const codes = new Set([...seededFor('preceptor'), 'academicstructure.manage_subjects']);

    expect(isScreenGranted('preceptor', 'gestion-academica', codes)).toBe(true);
  });

  it('given permissions still loading, when the menu is built, then only the role entries show', () => {
    expect(destinations('docente', null)).toEqual(parity.docente);
  });

  it('given a crm screen opened outside its role, when the module is resolved, then it is still a crm path', () => {
    expect(isCrmPath('docente', 'crm/tablero')).toBe(true);
  });

  it('given an extended menu entry, when the menu is grouped, then it lands in its own group', () => {
    const items = visibleMenuItems('preceptor', grantableMenuItemsFor('preceptor'), {
      permissionCodes: new Set([...seededFor('preceptor'), 'academicstructure.manage_preceptor_coverage', 'menu.show_preceptor_coverage']),
    });
    const people = groupMenuItems('preceptor', items).find((group) => group.id === 'people');

    expect(people.items.map((item) => item.to)).toContain('/preceptores');
  });

  it('given a teaching screen extended to a grouped role, when the menu is grouped, then it lands in coursework', () => {
    const items = visibleMenuItems('director', grantableMenuItemsFor('director'), {
      permissionCodes: new Set([...seededFor('director'), 'academicstructure.read_staff_assignments', 'menu.show_take_attendance', 'attendance.take']),
    });
    const extra = visibleMenuItems('subdirector', grantableMenuItemsFor('subdirector'), {
      permissionCodes: new Set([...seededFor('subdirector'), 'attendance.record', 'menu.show_take_attendance']),
    });
    const coursework = groupMenuItems('subdirector', extra).find((group) => group.id === 'coursework');

    expect(items.map((item) => item.to)).not.toContain('/tomar-asistencia');
    expect(coursework.items.map((item) => item.to)).toContain('/tomar-asistencia');
  });

  it('given a student or platform session, when screens are resolved, then staff screens stay closed', () => {
    const everything = new Set(ROLE_ROUTES.flatMap((route) => route.anyOf ?? [route.permission]));

    expect(isScreenGranted('alumno', 'personal', everything)).toBe(false);
    expect(isScreenGranted('platform_admin', 'personal', everything)).toBe(false);
  });
});
