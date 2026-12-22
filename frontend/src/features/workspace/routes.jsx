import { lazyPage } from '@/routes/lazyPage';
import { PAGE_TRAIL } from '@/routes/trails';
const AlumnoInicio = lazyPage(() => import('@/features/workspace/pages/AlumnoInicio'), 'AlumnoInicio');
const AlumnoCalendario = lazyPage(() => import('@/features/workspace/pages/AlumnoCalendario'), 'AlumnoCalendario');
const DocenteMisComisiones = lazyPage(() => import('@/features/workspace/pages/DocenteMisComisiones'), 'DocenteMisComisiones');
const StaffSectionRoster = lazyPage(() => import('@/features/workspace/pages/StaffSectionRoster'), 'StaffSectionRoster');
const DirectorAprobaciones = lazyPage(() => import('@/features/workspace/pages/DirectorAprobaciones'), 'DirectorAprobaciones');
const DirectorInicio = lazyPage(() => import('@/features/workspace/pages/StaffHome'), 'DirectorInicio');
const AdministrativoInicio = lazyPage(() => import('@/features/workspace/pages/StaffHome'), 'AdministrativoInicio');
const PreceptorInicio = lazyPage(() => import('@/features/workspace/pages/StaffHome'), 'PreceptorInicio');
const DocenteInicio = lazyPage(() => import('@/features/workspace/pages/StaffHome'), 'DocenteInicio');
const SubdirectorInicio = lazyPage(() => import('@/features/workspace/pages/StaffHome'), 'SubdirectorInicio');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['alumno'], path: 'inicio', element: <AlumnoInicio /> },
    { roles: ['alumno', 'docente', 'preceptor', 'administrativo', 'subdirector', 'director'], path: 'calendario', trail: [['Calendario']], element: <AlumnoCalendario /> },
    { roles: ['director'], path: 'inicio', element: <DirectorInicio /> },
    { roles: ['administrativo'], path: 'inicio', excludeSubdirector: true, element: <AdministrativoInicio /> },
    { roles: ['subdirector'], path: 'inicio', element: <SubdirectorInicio /> },
    { roles: ['preceptor'], path: 'inicio', element: <PreceptorInicio /> },
    { roles: ['docente'], path: 'inicio', element: <DocenteInicio /> },
    { roles: ['docente'], path: 'mis-comisiones', trail: [['Mis comisiones']], element: <DocenteMisComisiones /> },
    { roles: ['preceptor', 'director'], path: 'oferta-academica/ciclos/:cycleId/comisiones/:sectionId/inscriptos', trail: PAGE_TRAIL, element: <StaffSectionRoster /> },
    { roles: ['director'], path: 'aprobaciones', trail: [['Aprobaciones']], element: <DirectorAprobaciones /> },
  ],
};
