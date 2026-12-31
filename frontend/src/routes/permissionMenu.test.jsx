import { describe, expect, it } from 'vitest';
import { appPath, rolePrefix } from '@/lib/appPaths';
import { http, HttpResponse } from 'msw';
import { renderHook, waitFor } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { server } from '@/test/mocks/server';
import { useVisibleMenuItems } from '@/routes/useVisibleMenuItems';
import { menuItemsFor } from '@/routes/roleMenu';
import { allScreenPermissionCodes, requiredPermissionsFor } from '@/routes/permissionGating';
import { hasRealScreen } from '@/routes/menuAccess';

const API = 'http://localhost:8080';
const FILTERED_ROLES = ['docente', 'preceptor', 'administrativo', 'subdirector', 'director'];

const slugOf = (role, item) => item.to.slice(rolePrefix(role).length + 1);
const mappedSlugsOf = (role) =>
  menuItemsFor(role)
    .filter((item) => item.to.startsWith(`${rolePrefix(role)}/`))
    .map((item) => slugOf(role, item))
    .filter((slug) => hasRealScreen(role, slug) && requiredPermissionsFor(role, slug)?.length > 0);

function renderMenu(role) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  const wrapper = ({ children }) => <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>;
  return renderHook(() => useVisibleMenuItems(role, menuItemsFor(role)), { wrapper });
}

const hrefsOf = (result) => result.current.map((item) => item.to);

const menuPermissionCodes = () => FILTERED_ROLES.flatMap((role) => menuItemsFor(role).flatMap((item) => item.menuPermission ?? []));
const grants = (permissionCodes) => http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: [...permissionCodes, ...menuPermissionCodes()] }));

describe.each(FILTERED_ROLES)('menu of %s following the permission grid', (role) => {
  it('has at least one screen that follows a permission', () => {
    expect(mappedSlugsOf(role).length).toBeGreaterThan(0);
  });

  it('shows every screen when the role holds all the permissions', async () => {
    server.use(grants(allScreenPermissionCodes()));
    const { result } = renderMenu(role);

    await waitFor(() => mappedSlugsOf(role).forEach((slug) => expect(hrefsOf(result)).toContain(appPath(role, slug))));
  });

  it('hides a screen once its permission is taken away and keeps the unmapped ones', async () => {
    const [target] = mappedSlugsOf(role);
    const taken = new Set(requiredPermissionsFor(role, target));
    server.use(grants(allScreenPermissionCodes().filter((code) => !taken.has(code))));
    const { result } = renderMenu(role);

    await waitFor(() => expect(hrefsOf(result)).not.toContain(appPath(role, target)));
    expect(hrefsOf(result)).toContain(appPath(role, 'inicio'));
    const hidden = menuItemsFor(role)
      .map((item) => slugOf(role, item))
      .filter((slug) => !hrefsOf(result).includes(appPath(role, slug)) && hasRealScreen(role, slug));
    hidden.forEach((slug) => expect(requiredPermissionsFor(role, slug).every((code) => taken.has(code))).toBe(true));
  });

  it('shows the screen again when the permission is given back', async () => {
    const [target] = mappedSlugsOf(role);
    server.use(grants(requiredPermissionsFor(role, target)));
    const { result } = renderMenu(role);

    await waitFor(() => expect(hrefsOf(result)).toContain(appPath(role, target)));
  });

  it('hides everything mapped when the role has no permission at all, except unmapped screens', async () => {
    server.use(grants([]));
    const { result } = renderMenu(role);

    await waitFor(() => expect(hrefsOf(result)).not.toContain(appPath(role, mappedSlugsOf(role)[0])));
    mappedSlugsOf(role).forEach((slug) => expect(hrefsOf(result)).not.toContain(appPath(role, slug)));
    expect(hrefsOf(result)).toContain(appPath(role, 'inicio'));
  });

  it('hides nothing when the permissions cannot be loaded', async () => {
    server.use(http.get(`${API}/me/permissions`, () => new HttpResponse(null, { status: 500 })));
    const { result } = renderMenu(role);

    await new Promise((resolve) => setTimeout(resolve, 50));
    mappedSlugsOf(role).forEach((slug) => expect(hrefsOf(result)).toContain(appPath(role, slug)));
  });
});
