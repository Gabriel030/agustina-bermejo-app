import { describe, expect, it } from 'vitest';
import { withMenuPermissions } from './menuPermissionSync';

const SCREEN = 'document.debt-exception.issue';
const MENU = 'menu.show_debt_exception_certificates';

function permissions(granted) {
  return [
    { code: SCREEN, granted, extension: null },
    { code: MENU, granted, extension: null },
  ];
}

function sync({ granted, draft = [SCREEN], actorCodes = [MENU] }) {
  return [...withMenuPermissions({ role: 'PRECEPTOR', permissions: permissions(granted), draft: new Set(draft), actorCodes: new Set(actorCodes) })];
}

describe('withMenuPermissions', () => {
  it('addsTheMenuPermissionWhenTheScreenOpens', () => {
    expect(sync({ granted: false })).toEqual([SCREEN, MENU]);
  });

  it('removesTheMenuPermissionWhenTheScreenCloses', () => {
    expect(sync({ granted: true, actorCodes: [] })).toEqual([SCREEN, MENU]);
  });

  it('skipsTheMenuPermissionTheActorCannotGrant', () => {
    expect(sync({ granted: false, actorCodes: [] })).toEqual([SCREEN]);
  });
});
