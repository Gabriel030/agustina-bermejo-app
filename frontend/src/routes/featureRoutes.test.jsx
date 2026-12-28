import { describe, expect, it } from 'vitest';
import { isValidElement } from 'react';
import { ROLE_CONFIG } from '@/routes/roleConfig';
import { FEATURE_ROUTES, PUBLIC_ROUTES, SHARED_ROUTES, ROLE_ROUTES, roleRoutesFor } from '@/routes/featureRoutes';

const declaredRoutes = [
  ...PUBLIC_ROUTES.map((route) => ({ ...route, scope: 'public' })),
  ...SHARED_ROUTES.map((route) => ({ ...route, scope: 'shared' })),
  ...ROLE_ROUTES.map((route) => ({ ...route, scope: 'role' })),
];

describe('feature routes', () => {
  it('declares routes for every backend module', () => {
    expect(Object.keys(FEATURE_ROUTES).sort()).toEqual(
      [
        'academic-structure',
        'analytics',
        'announcements',
        'attendance',
        'audit',
        'backups',
        'billing',
        'broadcasts',
        'crm',
        'data-import',
        'enrollment',
        'evaluation',
        'graduation',
        'help',
        'identity',
        'informative-sessions',
        'institution',
        'news',
        'notifications',
        'permissions',
        'platform',
        'release-notes',
        'reports',
        'workspace',
      ].sort(),
    );
  });

  it.each(declaredRoutes.map((route) => [`${route.scope}:${route.roles?.join(',') ?? ''}:${route.path}`, route]))(
    'resolves a component for %s',
    (_name, route) => {
      expect(typeof route.path).toBe('string');
      expect(isValidElement(route.element)).toBe(true);
      expect(route.element.type).toBeTruthy();
    },
  );

  it('resolvesEveryLazyExport', async () => {
    const lazyRoutes = declaredRoutes.filter((route) => typeof route.element.type.preload === 'function');
    expect(lazyRoutes.length).toBeGreaterThan(50);
    const resolved = await Promise.all(lazyRoutes.map((route) => route.element.type.preload()));
    resolved.forEach((component) => expect(typeof component).toBe('function'));
  }, 120000);

  it('only targets roles that have a layout', () => {
    ROLE_ROUTES.forEach((route) => {
      route.roles.forEach((role) => expect(Object.keys(ROLE_CONFIG)).toContain(role));
    });
  });

  it('does not declare the same path twice for the same role', () => {
    Object.keys(ROLE_CONFIG).forEach((role) => {
      const paths = roleRoutesFor(role).map((route) => route.path);
      expect(new Set(paths).size).toBe(paths.length);
    });
  });
});
