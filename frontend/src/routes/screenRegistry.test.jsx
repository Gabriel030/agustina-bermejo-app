import { describe, expect, it } from 'vitest';
import { Navigate } from 'react-router-dom';
import { PUBLIC_ROUTES, SHARED_ROUTES, ROLE_ROUTES } from '@/routes/featureRoutes';
import { pageLabels } from '@/routes/roleMenu';
import { buildScreenRegistry, detectScreen } from './screenRegistry';

const screen = <div />;

describe('buildScreenRegistry', () => {
  it('buildsOneEntryPerNonRedirectRoute', () => {
    const registry = buildScreenRegistry({
      publicRoutes: [{ path: '/login', element: screen }],
      sharedRoutes: [
        { path: '/ayuda', trail: [['Ayuda']], element: screen },
        { path: '/viejo', element: <Navigate to="/ayuda" replace /> },
      ],
      roleRoutes: [{ roles: ['alumno', 'director'], path: 'perfil', element: screen }],
      labels: {},
    });

    expect(registry.map((entry) => entry.pattern)).toEqual(['/login', '/ayuda', '/alumno/perfil', '/director/perfil']);
  });

  it('namesEachScreenFromItsTrailOrMenuLabel', () => {
    const registry = buildScreenRegistry({
      publicRoutes: [],
      sharedRoutes: [{ path: '/instituciones/:id', trail: [['Institutos', 'institutos'], ['Detalle']], element: screen }],
      roleRoutes: [
        { roles: ['director'], path: 'alumnos', element: screen },
        { roles: ['director'], path: 'sin-nombre', element: screen },
      ],
      labels: { alumnos: 'Alumnos' },
    });

    expect(registry.map((entry) => entry.name)).toEqual(['Institutos › Detalle', 'Alumnos', null]);
  });
});

describe('detectScreen', () => {
  const registry = buildScreenRegistry({
    publicRoutes: [],
    sharedRoutes: [],
    roleRoutes: [
      { roles: ['director'], path: 'alumnos/:id', element: screen },
      { roles: ['director'], path: 'alumnos/nuevo', element: screen },
    ],
    labels: {},
  });

  it('prefersTheMatchWithFewerParams', () => {
    expect(detectScreen('/director/alumnos/nuevo', registry).pattern).toBe('/director/alumnos/nuevo');
  });

  it('neverIncludesQueryOrIdsInPattern', () => {
    const entry = detectScreen('/director/alumnos/42', registry);

    expect(entry.pattern).toBe('/director/alumnos/:id');
    expect(entry.paramCount).toBe(1);
    expect(registry.every((candidate) => !/[?#]|\d/.test(candidate.pattern))).toBe(true);
  });

  it('returnsNullForUnknownPath', () => {
    expect(detectScreen('/director/inexistente', registry)).toBeNull();
  });
});

describe('screen registry over the real route tables', () => {
  const SCREEN_NAME_DEBT = [
    '/login',
    '/registrarse',
    '/olvide-mi-contrasena',
    '/cambiar-contrasena',
    '/activar',
    '/verificar-email',
    '/revisar-cambio-email',
    '/cancelar-cambio-email',
    '/baja',
    '/no-autorizado',
    '/legal/terminos',
    '/legal/privacidad',
    '/confirmar-responsable',
    '/verificar/:code',
    '/catalogo',
    '/catalogo/carreras/:id',
    '/catalogo/cursos/:id',
    '/mis-solicitudes/:id',
    '/personal/:id',
    '/alumnos/:id',
    '/aprobaciones/oferta-academica',
    '/aprobaciones/oferta-academica/:id',
    '/gestion-academica/nueva',
    '/gestion-academica/:id',
    '/gestion-academica/carreras/nueva',
    '/gestion-academica/carreras/:id',
    '/gestion-academica/carreras/:id/editar',
    '/gestion-academica/cursos/nueva',
    '/gestion-academica/cursos/:id',
    '/gestion-academica/cursos/:id/editar',
    '/oferta-academica/carreras/:programaId',
    '/oferta-academica/cursos/:cursoId',
    '/oferta-academica/calendario',
    '/oferta-academica/nuevo-ciclo',
    '/periodos/nuevo',
    '/periodos/:termId/editar',
    '/solicitudes-de-ingreso/:id',
    '/inscripciones/listas-de-espera/:kind/:id',
    '/listas-de-espera/:kind/:id',
    '/mis-cursos/:id',
    '/mis-carreras/materias/:id',
    '/aprobaciones/excepciones/:id',
    '/mesas-de-examen/nuevo',
    '/mis-comisiones/:sectionId/cierre',
    '/cierre-de-comision/:sectionId',
    '/revisar-configuracion/:sectionId',
    '/oferta-academica/ciclos/:cycleId/comisiones/:sectionId/notas',
    '/pagos/notas-de-credito',
    '/pagos/curso/:enrollmentId',
    '/pagos/carrera/:enrollmentId',
    '/pagos/carrera/:enrollmentId/matricula-anticipada',
    '/facturacion/alumnos/:studentId/cargar-comprobante',
    '/facturacion/cuotas/:invoiceId/nota-de-credito',
    '/alumnos/:id/reembolsos/nuevo',
    '/alumnos/:id/descuentos/nuevo',
    '/descuentos/nuevo',
    '/descuentos/promociones/nueva',
    '/descuentos/:id',
    '/precios/:priceId',
    '/emision-mensual/:runId/borradores',
    '/aprobaciones/facturacion',
    '/aprobaciones/facturacion/:id',
    '/aprobaciones/:id',
    '/aprobaciones/egresos/:id',
    '/aprobaciones/excepciones-por-reclamo',
    '/aprobaciones/excepciones-por-reclamo/:id',
    '/constancias/excepciones/:id',
    '/egresos-por-verificar/:id',
    '/mis-comisiones/:sectionId',
    '/mis-comisiones/:sectionId/avisos/nuevo',
    '/mis-comisiones/:sectionId/avisos/:avisoId/editar',
    '/oferta-academica/ciclos/:cycleId/comisiones/:sectionId/avisos',
    '/oferta-academica/ciclos/:cycleId/comisiones/:sectionId/avisos/:announcementId',
    '/comunicaciones/:broadcastId',
    '/invitaciones/nueva',
    '/invitaciones/:waveId',
    '/invitaciones/:waveId/vista-previa',
    '/oferta-academica/ciclos/:cycleId/comisiones/:sectionId/inscriptos',
    '/importacion-inicial/nueva',
    '/importacion-inicial/:id',
    '/importacion-inicial/:id/deshacer',
  ];
  const SCREEN_NAME_DEBT_CEILING = 81;

  const realRegistry = buildScreenRegistry({
    publicRoutes: PUBLIC_ROUTES,
    sharedRoutes: SHARED_ROUTES,
    roleRoutes: ROLE_ROUTES,
    labels: pageLabels(),
  });

  const routeKeyOf = (entry) => (entry.roleBase ? entry.pattern.slice(`/${entry.roleBase}`.length) || '/' : entry.pattern);

  it('everyScreenRouteHasAName', () => {
    const nameless = new Set(realRegistry.filter((entry) => entry.name === null).map(routeKeyOf));

    expect([...nameless].filter((route) => !SCREEN_NAME_DEBT.includes(route))).toEqual([]);
    expect(SCREEN_NAME_DEBT.filter((route) => !nameless.has(route))).toEqual([]);
    expect(SCREEN_NAME_DEBT.length).toBeLessThanOrEqual(SCREEN_NAME_DEBT_CEILING);
  });
});
