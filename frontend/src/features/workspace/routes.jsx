import { lazyPage } from '@/routes/lazyPage';
import { PAGE_TRAIL } from '@/routes/trails';
const StaffHome = lazyPage(() => import('@/features/workspace/pages/StaffHome'), 'StaffHome');
const AlumnoInicio = lazyPage(() => import('@/features/workspace/pages/AlumnoInicio'), 'AlumnoInicio');
const AlumnoCalendario = lazyPage(() => import('@/features/workspace/pages/AlumnoCalendario'), 'AlumnoCalendario');
const DocenteMisComisiones = lazyPage(() => import('@/features/workspace/pages/DocenteMisComisiones'), 'DocenteMisComisiones');
const StaffSectionRoster = lazyPage(() => import('@/features/workspace/pages/StaffSectionRoster'), 'StaffSectionRoster');
const DirectorAprobaciones = lazyPage(() => import('@/features/workspace/pages/DirectorAprobaciones'), 'DirectorAprobaciones');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['alumno'], path: 'inicio', public: true, element: <AlumnoInicio /> },
    { roles: ['alumno', 'docente', 'preceptor', 'administrativo', 'subdirector', 'director'], path: 'calendario', public: true, trail: [['Calendario']], element: <AlumnoCalendario /> },
    { roles: ['director'], path: 'inicio', public: true, element: <StaffHome /> },
    { roles: ['administrativo'], path: 'inicio', public: true, excludeSubdirector: true, element: <StaffHome /> },
    { roles: ['subdirector'], path: 'inicio', public: true, element: <StaffHome /> },
    { roles: ['preceptor'], path: 'inicio', public: true, element: <StaffHome /> },
    { roles: ['docente'], path: 'inicio', public: true, element: <StaffHome /> },
    { roles: ['docente'], path: 'mis-comisiones', anyOf: ['academicstructure.read_staff_assignments', 'attendance.read_section'], trail: [['Mis comisiones']], element: <DocenteMisComisiones /> },
    { roles: ['preceptor', 'director'], path: 'oferta-academica/ciclos/:cycleId/comisiones/:sectionId/inscriptos', anyOf: ['enrollment.read_program_enrollments', 'enrollment.read_course_enrollments'], trail: PAGE_TRAIL, element: <StaffSectionRoster /> },
    { roles: ['director'], path: 'aprobaciones', anyOf: ['billing.read_authorization_requests', 'academicstructure.review_offering_cycle', 'academicstructure.review_subject', 'enrollment.read_director_approval_requests', 'graduation.approve_request', 'evaluation.read_evaluation_settings'], trail: [['Aprobaciones']], element: <DirectorAprobaciones /> },
  ],
};
