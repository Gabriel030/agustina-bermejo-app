import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes, generatePath, useLocation } from 'react-router-dom';
import { LegacyStaffRedirect } from '@/routes/staffRoutes';
import { roleRoutesFor, SHARED_ROUTES, PUBLIC_ROUTES } from '@/routes/featureRoutes';
import { readTabRole } from '@/lib/activeRole';
import { STAFF_ROLE_BASES } from '@/lib/appPaths';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ roles: ['DOCENTE', 'PRECEPTOR', 'ADMINISTRATIVO', 'SUBDIRECTOR', 'DIRECTOR'] }),
}));

const sample = (path) =>
  generatePath(`/${path}`, Object.fromEntries([...path.matchAll(/:(\w+)/g)].map(([, name]) => [name, '7'])));

function Landing() {
  const { pathname, search, hash } = useLocation();
  return <p data-testid="landing">{`${pathname}${search}${hash}`}</p>;
}

function follow(roleBase, url) {
  const view = render(
    <MemoryRouter initialEntries={[url]}>
      <Routes>
        <Route path={`/${roleBase}/*`} element={<LegacyStaffRedirect roleBase={roleBase} />} />
        <Route path="*" element={<Landing />} />
      </Routes>
    </MemoryRouter>,
  );
  const landed = screen.getByTestId('landing').textContent;
  view.unmount();
  return landed;
}

describe('legacy staff urls', () => {
  it.each(STAFF_ROLE_BASES)('redirects every %s url keeping query and hash', (roleBase) => {
    const paths = roleRoutesFor(roleBase).map((route) => route.path).filter((path) => path !== 'gestion-de-novedades');

    for (const path of paths) {
      expect(follow(roleBase, `/${roleBase}/${sample(path).slice(1)}?tab=x#y`)).toBe(`${sample(path)}?tab=x#y`);
    }
    expect(readTabRole()).toBe(roleBase.toUpperCase());
  });

  it('sends a bare role url to inicio', () => {
    expect(follow('docente', '/docente')).toBe('/inicio');
  });

  it('keeps the institute news screen apart from the release notes', () => {
    expect(follow('director', '/director/novedades')).toBe('/gestion-de-novedades');
  });

  it('has no staff path that collides with a shared or public screen', () => {
    const open = new Set([...SHARED_ROUTES, ...PUBLIC_ROUTES].map((route) => route.path));
    const colliding = STAFF_ROLE_BASES.flatMap((roleBase) => roleRoutesFor(roleBase)).filter((route) => open.has(`/${route.path}`));

    expect(colliding).toEqual([]);
  });
});
