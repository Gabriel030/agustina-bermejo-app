import { describe, expect, it } from 'vitest';
import { menuItemsFor, pagesFor } from '@/routes/roleMenu';
import { ROLE_CONFIG } from '@/routes/roleConfig';
import { roleRoutesFor } from '@/routes/featureRoutes';

const REDIRECTED_PAGE = 'inicio';
const PLACEHOLDER_PAGES = {
  administrativo: ['constancias'],
  director: ['constancias'],
};

describe('menu items and registered routes', () => {
  it('registersARouteForEveryMenuItemOfEveryRole', () => {
    const uncovered = [];
    for (const role of Object.keys(ROLE_CONFIG)) {
      const paths = new Set(roleRoutesFor(role).map((route) => route.path));
      const allowed = new Set(PLACEHOLDER_PAGES[role] ?? []);
      for (const slug of pagesFor(role)) {
        if (slug !== REDIRECTED_PAGE && !paths.has(slug) && !allowed.has(slug)) uncovered.push(`${role}:${slug}`);
      }
    }
    expect(uncovered).toEqual([]);
  });

  it('keepsTheRouterRoleConfigInSyncWithTheMenu', () => {
    for (const role of Object.keys(ROLE_CONFIG)) {
      expect(ROLE_CONFIG[role].pages).toEqual(pagesFor(role));
    }
  });

  it('pointsEveryExternalMenuEntryToAnAbsolutePath', () => {
    for (const role of Object.keys(ROLE_CONFIG)) {
      for (const entry of menuItemsFor(role)) {
        expect(entry.to.startsWith('/')).toBe(true);
      }
    }
  });
});
