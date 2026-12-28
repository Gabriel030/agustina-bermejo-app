import { describe, expect, it } from 'vitest';
import effective from '../../../backend/src/test/resources/security/role-effective-permissions.json';
import { ROLE_ROUTES, roleRoutesFor } from '@/routes/featureRoutes';
import { allScreenPermissionCodes, isScreenGranted } from '@/routes/permissionGating';
import screenPermissionCodes from '@/test/mocks/screenPermissionCodes.json';
import { ROLE_CONFIG } from '@/routes/roleConfig';

const seeded = effective.roles ?? effective;
const STAFF = ['docente', 'preceptor', 'administrativo', 'subdirector', 'director'];

const DENIED_BY_THE_SEEDED_GRID = {
  preceptor: ['crm/cobranza', 'crm/campanias', 'crm/campanias/nueva', 'crm/campanias/:campaignId'],
  administrativo: ['crm/campanias/nueva'],
  subdirector: ['crm/campanias/nueva'],
};

describe('route permissions', () => {
  it('givenEveryRoleRoute_whenItIsDeclared_thenItStatesPermissionOrPublic', () => {
    const undeclared = ROLE_ROUTES.filter((route) => !route.public && !route.permission && !route.anyOf?.length).map((route) => route.path);
    expect(undeclared).toEqual([]);
  });

  it('givenStaffRoutes_whenPublic_thenOnlyHomeAndCalendar', () => {
    const open = STAFF.flatMap((role) => roleRoutesFor(role).filter((route) => route.public).map((route) => route.path));
    expect([...new Set(open)].sort()).toEqual(['calendario', 'inicio']);
  });

  it.each(Object.keys(ROLE_CONFIG))('givenTheSeededGrid_whenRole%s_thenItKeepsEveryRouteItHad', (role) => {
    const codes = new Set(seeded[role.toUpperCase()] ?? []);
    const lost = roleRoutesFor(role).map((route) => route.path).filter((path) => !isScreenGranted(role, path, codes));
    expect(lost).toEqual(DENIED_BY_THE_SEEDED_GRID[role] ?? []);
  });

  it.each(STAFF)('givenNoPermissions_whenRole%s_thenOnlyPublicRoutesRemain', (role) => {
    const reachable = roleRoutesFor(role).filter((route) => isScreenGranted(role, route.path, new Set()));
    expect(reachable.every((route) => route.public)).toBe(true);
  });

  it('givenTheMockedGrant_whenRoutesChange_thenItListsEveryDeclaredCode', () => {
    expect(screenPermissionCodes).toEqual(allScreenPermissionCodes());
  });
});
