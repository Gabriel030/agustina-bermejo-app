import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { menuItemsFor } from '@/routes/roleMenu';
import { visibleMenuItems } from '@/routes/menuAccess';
import { requiredPermissionsFor } from '@/routes/permissionGating';
import { appPath } from '@/lib/appPaths';
import parity from '@/routes/menuParity.fixture.json';

const effective = JSON.parse(readFileSync('../backend/src/test/resources/security/role-effective-permissions.json', 'utf8'));
const destinations = (role, permissionCodes) => visibleMenuItems(role, menuItemsFor(role), { permissionCodes }).map((item) => item.to);
const publicDestinations = (role) => [appPath(role, 'inicio'), appPath(role, 'calendario')];

describe('menu built from permissions', () => {
  it.each(Object.keys(parity))('keeps the same menu as before for %s', (role) => {
    expect(destinations(role, new Set(effective[role.toUpperCase()])).sort()).toEqual([...parity[role]].sort());
  });

  it('keeps the teacher menu order', () => {
    expect(destinations('docente', new Set(effective.DOCENTE))).toEqual(parity.docente);
  });

  it('shows a single item to a role with a single permission', () => {
    const [code] = requiredPermissionsFor('director', 'alumnos');
    const shown = destinations('director', new Set([code])).filter((to) => !publicDestinations('director').includes(to));
    expect(shown).toEqual([appPath('director', 'alumnos')]);
  });

});
