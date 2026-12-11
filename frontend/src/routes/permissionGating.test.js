import { describe, expect, it } from 'vitest';
import { allScreenPermissionCodes, followsPermissionGrid, isScreenGranted, requiredPermissionsFor } from '@/routes/permissionGating';

describe('permission gating', () => {
  it('shows every screen while the permissions are not known', () => {
    expect(isScreenGranted('director', 'permisos', null)).toBe(true);
    expect(isScreenGranted('administrativo', 'auditoria', undefined)).toBe(true);
  });

  it('hides a mapped screen when the person lacks its permission and shows it when granted', () => {
    expect(isScreenGranted('director', 'permisos', new Set())).toBe(false);
    expect(isScreenGranted('director', 'permisos', new Set(['identity.read_permission_grid']))).toBe(true);
  });

  it('never hides a screen that has no mapped permission', () => {
    expect(requiredPermissionsFor('director', 'inicio')).toBeNull();
    expect(isScreenGranted('director', 'inicio', new Set())).toBe(true);
    expect(isScreenGranted('director', 'pantalla-que-no-existe', new Set())).toBe(true);
  });

  it.each(['alumno', 'platform_admin'])('does not filter the screens of %s', (role) => {
    expect(followsPermissionGrid(role)).toBe(false);
    expect(isScreenGranted(role, 'permisos', new Set())).toBe(true);
  });

  it.each(['docente', 'preceptor', 'administrativo', 'subdirector', 'director'])('filters the screens of %s', (role) => {
    expect(followsPermissionGrid(role)).toBe(true);
  });

  it('lists every mapped code once and in order', () => {
    const codes = allScreenPermissionCodes();
    expect(codes.length).toBeGreaterThan(0);
    expect(codes).toEqual([...new Set(codes)].sort());
  });
});
