import { beforeEach, describe, expect, it, vi } from 'vitest';
import { render } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { RoleSync } from '@/components/RoleSync';
import { readLastRole, readTabRole, writeLastRole, writeTabRole } from '@/lib/activeRole';

let currentUser;

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: currentUser }),
}));

function syncAt(path) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <RoleSync />
    </MemoryRouter>,
  );
}

beforeEach(() => {
  currentUser = { id: 7, roles: ['PRECEPTOR', 'DOCENTE'] };
});

describe('RoleSync', () => {
  it('pins the last used role to the tab on screens without a role', () => {
    writeLastRole(7, 'DOCENTE');

    syncAt('/perfil');

    expect(readTabRole()).toBe('DOCENTE');
  });

  it('does not record a last used role on screens without a role', () => {
    syncAt('/elegir-rol');

    expect(readTabRole()).toBe('PRECEPTOR');
    expect(readLastRole(7)).toBeNull();
  });

  it('keeps the tab role when another tab changes the last used one', () => {
    writeTabRole('PRECEPTOR');
    writeLastRole(7, 'DOCENTE');

    syncAt('/perfil');

    expect(readTabRole()).toBe('PRECEPTOR');
  });

  it('moves the tab to the role of the url', () => {
    writeTabRole('PRECEPTOR');

    syncAt('/docente/inicio');

    expect(readTabRole()).toBe('DOCENTE');
    expect(readLastRole(7)).toBe('DOCENTE');
  });
});
