import { afterEach, describe, expect, it } from 'vitest';
import { needsRoleSwitch, roleToRequest } from '@/api/activeRoleSession';

const token = `header.${btoa(JSON.stringify({ roles: ['DOCENTE', 'PRECEPTOR'], activeRole: 'PRECEPTOR' }))}.signature`;

describe('activeRoleSession', () => {
  afterEach(() => {
    window.history.pushState({}, '', '/');
    sessionStorage.removeItem('activeRole.tab');
  });

  it('switches when the url points to another held role', () => {
    window.history.pushState({}, '', '/docente/inicio');

    expect(needsRoleSwitch(token)).toBe(true);
    expect(roleToRequest(token, [])).toBe('DOCENTE');
  });

  it('keeps the current role on screens without a role prefix', () => {
    window.history.pushState({}, '', '/catalogo');

    expect(needsRoleSwitch(token)).toBe(false);
    expect(roleToRequest(token, [])).toBe('PRECEPTOR');
  });

  it('asks for the role of the url when there is no token yet', () => {
    window.history.pushState({}, '', '/docente/inicio');

    expect(roleToRequest(null, ['DOCENTE'])).toBe('DOCENTE');
  });

  it('asks for the role of the tab on screens without a role prefix', () => {
    window.history.pushState({}, '', '/catalogo');
    sessionStorage.setItem('activeRole.tab', 'DOCENTE');

    expect(needsRoleSwitch(token)).toBe(true);
    expect(roleToRequest(token, [])).toBe('DOCENTE');
  });
});
