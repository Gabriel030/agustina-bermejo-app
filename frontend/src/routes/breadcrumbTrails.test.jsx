import { beforeEach, describe, expect, it, vi } from 'vitest';
import { writeTabRole } from '@/lib/activeRole';
import { appPath } from '@/lib/appPaths';
import { renderHook } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter, Navigate } from 'react-router-dom';
import { useBreadcrumb } from '@/hooks/useBreadcrumb';
import { ROLE_ROUTES, SHARED_ROUTES } from '@/routes/featureRoutes';
import { PAGE_TRAIL } from '@/routes/trails';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const screens = [
  ...ROLE_ROUTES.flatMap((route) => route.roles.map((role) => [appPath(role, route.path), route, role])),
  ...SHARED_ROUTES.map((route) => [route.path, route, null]),
].filter(([, route]) => route.path !== 'inicio' && route.element.type !== Navigate && !route.path.startsWith('listas-de-espera'));

function trailAt(url, role) {
  if (role) writeTabRole(role.toUpperCase());
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  const wrapper = ({ children }) => (
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[url]}>{children}</MemoryRouter>
    </QueryClientProvider>
  );
  return renderHook(() => useBreadcrumb(), { wrapper }).result.current;
}

describe('breadcrumb trails', () => {
  beforeEach(() => writeTabRole('DIRECTOR'));

  it.each(screens)('%s declares a trail', (path, route, role) => {
    expect(route.trail).toBeDefined();
    const trail = trailAt(path.replace(/:[A-Za-z]+/g, '1'), role);
    expect(trail.length > 0).toBe(route.trail !== PAGE_TRAIL);
  });

  it('builds role relative links from a declared trail', () => {
    expect(trailAt('/precios/4/nueva-version')).toEqual([{ label: 'Precios', to: '/precios' }, { label: 'Nueva versión' }]);
    expect(trailAt('/alumno/pagos/4/online')).toEqual([{ label: 'Mis pagos', to: '/alumno/pagos' }, { label: 'Pagar cuota' }]);
  });

  it('places billing runs under the Facturación group and the account statements screen', () => {
    expect(trailAt('/corridas-de-facturacion')).toEqual([
      { label: 'Facturación', to: '/facturacion' },
      { label: 'Estados de cuenta', to: '/facturacion' },
      { label: 'Corridas de facturación' },
    ]);
    expect(trailAt('/corridas-de-facturacion/9').map((item) => item.label)).toEqual([
      'Facturación',
      'Estados de cuenta',
      'Corridas de facturación',
      'Detalle de la corrida',
    ]);
  });

  it('keeps the enrollment params in a nested trail', () => {
    expect(trailAt('/alumnos/7/inscribir')[1]).toEqual({ label: 'Legajo', to: '/alumnos/7' });
  });

  it('shows the open procedure below Trámites and links back to it', () => {
    const trail = trailAt('/alumno/mis-carreras?tab=tramites&carrera=3&tramite=egreso');
    expect(trail.map((item) => item.label)).toEqual(['Mis carreras', 'Trámites', 'Solicitud de egreso']);
    expect(trail[1].to).toBe('/alumno/mis-carreras?tab=tramites&carrera=3');
  });
});
