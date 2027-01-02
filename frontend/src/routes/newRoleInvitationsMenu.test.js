import { describe, expect, it } from 'vitest';
import { visibleMenuItems } from '@/routes/menuAccess';
import { menuItemsFor } from '@/routes/roleMenu';

const invitationItemsWith = (codes) =>
  visibleMenuItems('secretaria', menuItemsFor('secretaria'), { permissionCodes: new Set(codes) })
    .filter((item) => item.to.endsWith('/invitaciones'));

describe('invitations menu of a new role', () => {
  it('appears with the permission to read invitation waves', () => {
    expect(invitationItemsWith(['notification.read_invitation_waves'])).toHaveLength(1);
  });

  it('stays hidden without it', () => {
    expect(invitationItemsWith(['identity.read_students'])).toHaveLength(0);
  });
});
