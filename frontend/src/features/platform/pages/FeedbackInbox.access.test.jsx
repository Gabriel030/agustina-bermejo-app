import { describe, expect, it } from 'vitest';
import { roleRoutesFor } from '@/routes/featureRoutes';
import { menuItemsFor, pagesFor } from '@/routes/roleMenu';

const ROLES = ['platform_admin', 'director', 'subdirector', 'administrativo', 'preceptor', 'docente', 'alumno'];

describe('FeedbackInbox access', () => {
  it('isReachableOnlyForPlatformAdmin', () => {
    const rolesWithTheScreen = ROLES.filter((role) => roleRoutesFor(role).some((route) => route.path === 'feedback'));
    const rolesWithTheMenuEntry = ROLES.filter((role) => pagesFor(role).includes('feedback'));

    expect(rolesWithTheScreen).toEqual(['platform_admin']);
    expect(rolesWithTheMenuEntry).toEqual(['platform_admin']);
    expect(menuItemsFor('platform_admin').map((item) => item.to)).toContain('/platform_admin/feedback');
  });
});
