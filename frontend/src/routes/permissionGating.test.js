import { describe, expect, it } from 'vitest';
import { allScreenPermissionCodes, isScreenGranted, needsPermissions, requiredPermissionsFor } from '@/routes/permissionGating';

describe('permission gating', () => {
  it('denies a protected screen while the permissions are not known', () => {
    expect(isScreenGranted('director', 'permisos', null)).toBe(false);
    expect(isScreenGranted('administrativo', 'precios', undefined)).toBe(false);
  });

  it('hides a protected screen when the person lacks its permission and shows it when granted', () => {
    expect(isScreenGranted('director', 'permisos', new Set())).toBe(false);
    expect(isScreenGranted('director', 'permisos', new Set(['identity.read_permission_grid']))).toBe(true);
  });

  it('protects a subroute with its own permission', () => {
    expect(isScreenGranted('director', 'alumnos/:id', new Set())).toBe(false);
    expect(isScreenGranted('director', 'alumnos/:id', new Set(['identity.read_students']))).toBe(true);
  });

  it('denies a screen that has no route and allows the public ones', () => {
    expect(requiredPermissionsFor('director', 'pantalla-que-no-existe')).toBeNull();
    expect(isScreenGranted('director', 'pantalla-que-no-existe', new Set())).toBe(false);
    expect(isScreenGranted('director', 'inicio', null)).toBe(true);
  });

  it.each(['alumno', 'platform_admin'])('asks no permissions for the screens of %s', (role) => {
    expect(needsPermissions(role)).toBe(false);
  });

  it.each(['docente', 'preceptor', 'administrativo', 'subdirector', 'director'])('asks permissions for the screens of %s', (role) => {
    expect(needsPermissions(role)).toBe(true);
  });

  it('lists every declared code once and in order', () => {
    const codes = allScreenPermissionCodes();
    expect(codes.length).toBeGreaterThan(0);
    expect(codes).toEqual([...new Set(codes)].sort());
  });
});
