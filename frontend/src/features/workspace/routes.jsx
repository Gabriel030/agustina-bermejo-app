import { lazyPage } from '@/routes/lazyPage';
const AlumnoInicio = lazyPage(() => import('@/features/workspace/pages/AlumnoInicio'), 'AlumnoInicio');
const AlumnoCalendario = lazyPage(() => import('@/features/workspace/pages/AlumnoCalendario'), 'AlumnoCalendario');
const DocenteMisComisiones = lazyPage(() => import('@/features/workspace/pages/DocenteMisComisiones'), 'DocenteMisComisiones');
const StaffSectionRoster = lazyPage(() => import('@/features/workspace/pages/StaffSectionRoster'), 'StaffSectionRoster');
const DirectorAprobaciones = lazyPage(() => import('@/features/workspace/pages/DirectorAprobaciones'), 'DirectorAprobaciones');
const DirectorInicio = lazyPage(() => import('@/features/workspace/pages/StaffHome'), 'DirectorInicio');
const AdministrativoInicio = lazyPage(() => import('@/features/workspace/pages/StaffHome'), 'AdministrativoInicio');
const SubdirectorInicio = lazyPage(() => import('@/features/workspace/pages/StaffHome'), 'SubdirectorInicio');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['alumno'], path: 'inicio', element: <AlumnoInicio /> },
    { roles: ['alumno'], path: 'calendario', element: <AlumnoCalendario /> },
    { roles: ['director'], path: 'inicio', element: <DirectorInicio /> },
    { roles: ['administrativo'], path: 'inicio', excludeSubdirector: true, element: <AdministrativoInicio /> },
    { roles: ['subdirector'], path: 'inicio', element: <SubdirectorInicio /> },
    { roles: ['docente'], path: 'mis-comisiones', element: <DocenteMisComisiones /> },
    { roles: ['preceptor', 'director'], path: 'oferta-academica/ciclos/:cycleId/comisiones/:sectionId/inscriptos', element: <StaffSectionRoster /> },
    { roles: ['director'], path: 'aprobaciones', element: <DirectorAprobaciones /> },
  ],
};
