const Catalogo = lazyPage(() => import('@/features/enrollment/pages/Catalogo'), 'Catalogo');
const DetalleCarrera = lazyPage(() => import('@/features/enrollment/pages/DetalleCarrera'), 'DetalleCarrera');
const DetalleCurso = lazyPage(() => import('@/features/enrollment/pages/DetalleCurso'), 'DetalleCurso');
const InscripcionCarrera = lazyPage(() => import('@/features/enrollment/pages/InscripcionCarrera'), 'InscripcionCarrera');
const InscripcionCurso = lazyPage(() => import('@/features/enrollment/pages/InscripcionCurso'), 'InscripcionCurso');
const DetalleSolicitud = lazyPage(() => import('@/features/enrollment/pages/DetalleSolicitud'), 'DetalleSolicitud');
const AlumnoMisCursos = lazyPage(() => import('@/features/enrollment/pages/AlumnoMisCursos'), 'AlumnoMisCursos');
const StudentCourseDetail = lazyPage(() => import('@/features/enrollment/pages/StudentCourseDetail'), 'StudentCourseDetail');
const AlumnoMisCarreras = lazyPage(() => import('@/features/workspace/pages/AlumnoMisCarreras'), 'AlumnoMisCarreras');
const AlumnoMateriaDetalle = lazyPage(() => import('@/features/workspace/pages/AlumnoMateriaDetalle'), 'AlumnoMateriaDetalle');
const DirectorExcepcionDetalle = lazyPage(() => import('@/features/enrollment/pages/DirectorExcepcionDetalle'), 'DirectorExcepcionDetalle');
const InscribirAlumno = lazyPage(() => import('@/features/enrollment/pages/InscribirAlumno'), 'InscribirAlumno');
const SolicitudesDeIngreso = lazyPage(() => import('@/features/enrollment/pages/SolicitudesDeIngreso'), 'SolicitudesDeIngreso');
const SolicitudDeIngresoDetalle = lazyPage(() => import('@/features/enrollment/pages/SolicitudDeIngresoDetalle'), 'SolicitudDeIngresoDetalle');
const ListasDeEspera = lazyPage(() => import('@/features/enrollment/pages/ListasDeEspera'), 'ListasDeEspera');
const ListaDeEsperaDetalle = lazyPage(() => import('@/features/enrollment/pages/ListaDeEsperaDetalle'), 'ListaDeEsperaDetalle');
const BajasDeCurso = lazyPage(() => import('@/features/enrollment/pages/BajasDeCurso'), 'BajasDeCurso');
const ReunionesInformativas = lazyPage(() => import('@/features/enrollment/pages/ReunionesInformativas'), 'ReunionesInformativas');
const PadronAlumnos = lazyPage(() => import('@/features/identity/pages/PadronAlumnos'), 'PadronAlumnos');
import { Navigate } from 'react-router-dom';
import { LegacyWaitlistDetailRedirect } from '@/features/enrollment/components/LegacyWaitlistDetailRedirect';
import { lazyPage } from '@/routes/lazyPage';
import { ApprovalsTypeRedirect } from '@/features/workspace/components/ApprovalsTypeRedirect';
import { HOOK_TRAIL, PAGE_TRAIL } from '@/routes/trails';

export const routes = {
  public: [],
  shared: [
    { path: '/catalogo', trail: PAGE_TRAIL, element: <Catalogo /> },
    { path: '/catalogo/carreras/:id', trail: PAGE_TRAIL, element: <DetalleCarrera /> },
    { path: '/catalogo/carreras/:id/inscribirme', trail: [['Oferta académica', '/catalogo'], ['Carrera', '/catalogo/carreras/:id'], ['Inscripción']], element: <InscripcionCarrera /> },
    { path: '/catalogo/cursos/:id', trail: PAGE_TRAIL, element: <DetalleCurso /> },
    { path: '/catalogo/cursos/:id/inscribirme', trail: [['Oferta académica', '/catalogo'], ['Curso', '/catalogo/cursos/:id'], ['Inscripción']], element: <InscripcionCurso /> },
    { path: '/mis-solicitudes', element: <Navigate to="/catalogo?tab=mis-solicitudes" replace /> },
    { path: '/mis-solicitudes/:id', trail: PAGE_TRAIL, element: <DetalleSolicitud /> },
  ],
  role: [
    { roles: ['preceptor', 'administrativo', 'director'], path: 'alumnos', permission: 'identity.read_students', trail: [['Alumnos']], element: <PadronAlumnos /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'alumnos/:id/inscribir', anyOf: ['enrollment.enroll_in_subject_section', 'enrollment.create_program_enrollment', 'enrollment.create_course_enrollment'], trail: [['Alumnos', 'alumnos'], ['Legajo', 'alumnos/:id'], ['Inscribir']], element: <InscribirAlumno /> },
    { roles: ['preceptor', 'administrativo'], path: 'solicitudes-de-ingreso', permission: 'enrollment.read_program_applications', trail: [['Solicitudes de ingreso']], element: <SolicitudesDeIngreso /> },
    { roles: ['preceptor', 'administrativo'], path: 'solicitudes-de-ingreso/:id', permission: 'enrollment.read_program_applications', trail: PAGE_TRAIL, element: <SolicitudDeIngresoDetalle /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'inscripciones/listas-de-espera', permission: 'enrollment.read_waitlists', trail: PAGE_TRAIL, element: <ListasDeEspera /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'inscripciones/listas-de-espera/:kind/:id', permission: 'enrollment.read_waitlists', trail: PAGE_TRAIL, element: <ListaDeEsperaDetalle /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'inscripciones/bajas-de-curso', permission: 'enrollment.read_course_enrollments', trail: PAGE_TRAIL, element: <BajasDeCurso /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'listas-de-espera', permission: 'enrollment.read_waitlists', element: <Navigate to="../inscripciones/listas-de-espera" replace /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'listas-de-espera/:kind/:id', permission: 'enrollment.read_waitlists', element: <LegacyWaitlistDetailRedirect /> },
    { roles: ['alumno'], path: 'mis-cursos', public: true, trail: [['Mis cursos']], element: <AlumnoMisCursos /> },
    { roles: ['alumno'], path: 'mis-cursos/:id', public: true, trail: HOOK_TRAIL, element: <StudentCourseDetail /> },
    { roles: ['alumno'], path: 'reuniones-informativas', public: true, trail: [['Reuniones informativas']], element: <ReunionesInformativas /> },
    { roles: ['alumno'], path: 'mis-carreras', public: true, trail: HOOK_TRAIL, element: <AlumnoMisCarreras /> },
    { roles: ['alumno'], path: 'mis-carreras/materias/:id', public: true, trail: HOOK_TRAIL, element: <AlumnoMateriaDetalle /> },
    { roles: ['director'], path: 'aprobaciones/excepciones', permission: 'enrollment.read_director_approval_requests', trail: [['Aprobaciones', 'aprobaciones'], ['Excepciones']], element: <ApprovalsTypeRedirect type="excepciones" /> },
    { roles: ['director'], path: 'aprobaciones/excepciones/:id', permission: 'enrollment.read_director_approval_requests', trail: PAGE_TRAIL, element: <DirectorExcepcionDetalle /> },
  ],
};
