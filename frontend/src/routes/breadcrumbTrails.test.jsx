import { describe, expect, it } from 'vitest';
import { renderHook } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter, Navigate } from 'react-router-dom';
import { useBreadcrumb } from '@/hooks/useBreadcrumb';
import { ROLE_ROUTES, SHARED_ROUTES } from '@/routes/featureRoutes';
import { PAGE_TRAIL } from '@/routes/trails';

const screens = [
  ...ROLE_ROUTES.flatMap((route) => route.roles.map((role) => [`/${role}/${route.path}`, route])),
  ...SHARED_ROUTES.map((route) => [route.path, route]),
].filter(([, route]) => route.path !== 'inicio' && route.element.type !== Navigate && !route.path.startsWith('listas-de-espera'));

function trailAt(url) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  const wrapper = ({ children }) => (
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[url]}>{children}</MemoryRouter>
    </QueryClientProvider>
  );
  return renderHook(() => useBreadcrumb(), { wrapper }).result.current;
}

describe('breadcrumb trails', () => {
  it.each(screens)('%s declares a trail', (path, route) => {
    expect(route.trail).toBeDefined();
    const trail = trailAt(path.replace(/:[A-Za-z]+/g, '1'));
    expect(trail.length > 0).toBe(route.trail !== PAGE_TRAIL);
  });

  it('builds role relative links from a declared trail', () => {
    expect(trailAt('/director/precios/4/nueva-version')).toEqual([{ label: 'Precios', to: '/director/precios' }, { label: 'Nueva versión' }]);
    expect(trailAt('/alumno/pagos/4/online')).toEqual([{ label: 'Mis pagos', to: '/alumno/pagos' }, { label: 'Pago online' }]);
  });

  it('places billing runs under the Facturación group and the account statements screen', () => {
    expect(trailAt('/administrativo/corridas-de-facturacion')).toEqual([
      { label: 'Facturación', to: '/administrativo/facturacion' },
      { label: 'Estados de cuenta', to: '/administrativo/facturacion' },
      { label: 'Corridas de facturación' },
    ]);
    expect(trailAt('/director/corridas-de-facturacion/9').map((item) => item.label)).toEqual([
      'Facturación',
      'Estados de cuenta',
      'Corridas de facturación',
      'Detalle de la corrida',
    ]);
  });

  it('keeps the enrollment params in a nested trail', () => {
    expect(trailAt('/director/alumnos/7/inscribir')[1]).toEqual({ label: 'Legajo', to: '/director/alumnos/7' });
  });

  it('shows the open procedure below Trámites and links back to it', () => {
    const trail = trailAt('/alumno/mis-carreras?tab=tramites&carrera=3&tramite=egreso');
    expect(trail.map((item) => item.label)).toEqual(['Mis carreras', 'Trámites', 'Solicitud de egreso']);
    expect(trail[1].to).toBe('/alumno/mis-carreras?tab=tramites&carrera=3');
  });
});
