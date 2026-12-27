import { beforeEach, describe, expect, it, vi } from 'vitest';
import { render } from '@testing-library/react';
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom';
import { ProtectedRoute } from '@/routes/ProtectedRoute';
import { ROLE_ROUTES, roleRoutesFor } from '@/routes/featureRoutes';
import { menuItemsFor, pagesFor } from '@/routes/roleMenu';
import { visibleMenuItems } from '@/routes/menuAccess';
import { ROLE_CONFIG } from '@/routes/roleConfig';

let auth;

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => auth,
}));

const ROLES = Object.keys(ROLE_CONFIG);

function slugOf(role, to) {
  const prefix = `/${role}/`;
  return to.startsWith(prefix) ? to.slice(prefix.length) : to;
}

function rolesByKey(entriesByRole) {
  const rolesOfKey = new Map();
  ROLES.forEach((role) => {
    entriesByRole[role].forEach((key) => {
      rolesOfKey.set(key, [...(rolesOfKey.get(key) ?? []), role]);
    });
  });
  return rolesOfKey;
}

function matrixLines(kind, entriesByRole) {
  return [...rolesByKey(entriesByRole).entries()]
    .map(([key, roles]) => `${kind}|${key}|${roles.join(',')}`)
    .sort();
}

function routePathsByRole() {
  return Object.fromEntries(ROLES.map((role) => [role, roleRoutesFor(role).map((route) => route.path)]));
}

function pagesByRole() {
  return Object.fromEntries(ROLES.map((role) => [role, pagesFor(role)]));
}

function visibleMenuByRole(options) {
  return Object.fromEntries(
    ROLES.map((role) => [
      role,
      visibleMenuItems(role, menuItemsFor(role), options).map((item) => slugOf(role, item.to)),
    ]),
  );
}

function LocationProbe() {
  const location = useLocation();
  return <span data-testid="redirected">{location.pathname}</span>;
}

function outcomeOf(sessionRole, targetRole) {
  auth = { usuario: { id: 9, roles: [sessionRole.toUpperCase()] }, roles: [sessionRole.toUpperCase()] };
  const { container, unmount } = render(
    <MemoryRouter initialEntries={[`/${targetRole}/alumnos/1`]}>
      <Routes>
        <Route
          path={`/${targetRole}/*`}
          element={<ProtectedRoute rol={targetRole.toUpperCase()}><span>allowed</span></ProtectedRoute>}
        />
        <Route path="*" element={<LocationProbe />} />
      </Routes>
    </MemoryRouter>,
  );
  const outcome = container.textContent;
  unmount();
  return outcome;
}

function accessLines() {
  return ROLES.flatMap((sessionRole) =>
    ROLES.map((targetRole) => `access|session=${sessionRole}|area=${targetRole}|${outcomeOf(sessionRole, targetRole)}`),
  );
}

beforeEach(() => {
  localStorage.clear();
});

describe('role route matrix', () => {
  it('given every role, when the app resolves its routes, then the route x role matrix is frozen', () => {
    expect(matrixLines('route', routePathsByRole())).toMatchSnapshot();
  });

  it('given every role, when the app lists its pages, then the page x role matrix is frozen', () => {
    expect(matrixLines('page', pagesByRole())).toMatchSnapshot();
  });

  it('given every role, when the app filters its menu, then the visible menu x role matrix is frozen', () => {
    expect(matrixLines('menu', visibleMenuByRole({}))).toMatchSnapshot();
  });

  it('given billing and crm disabled, when the app filters the menu, then the module-less menu x role matrix is frozen', () => {
    const options = { billingEnabled: false, crmEnabled: false };
    expect(matrixLines('menu-no-modules', visibleMenuByRole(options))).toMatchSnapshot();
  });

  it('given a session role and an area, when the protected route decides, then the session x area matrix is frozen', () => {
    expect(accessLines()).toMatchSnapshot();
  });

  it('given every role route, when subdirector inheritance applies, then subdirector reaches each administrativo route not excluded', () => {
    const inherited = ROLE_ROUTES.filter(
      (route) => route.roles.includes('administrativo') && !route.excludeSubdirector,
    ).map((route) => route.path);
    const subdirectorPaths = roleRoutesFor('subdirector').map((route) => route.path);
    expect(inherited.filter((path) => !subdirectorPaths.includes(path))).toEqual([]);
  });
});
