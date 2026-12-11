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
const DirectorAprobacionesExcepciones = lazyPage(() => import('@/features/enrollment/pages/DirectorAprobacionesExcepciones'), 'DirectorAprobacionesExcepciones');
const DirectorExcepcionDetalle = lazyPage(() => import('@/features/enrollment/pages/DirectorExcepcionDetalle'), 'DirectorExcepcionDetalle');
const InscribirAlumno = lazyPage(() => import('@/features/enrollment/pages/InscribirAlumno'), 'InscribirAlumno');
const SolicitudesDeIngreso = lazyPage(() => import('@/features/enrollment/pages/SolicitudesDeIngreso'), 'SolicitudesDeIngreso');
const SolicitudDeIngresoDetalle = lazyPage(() => import('@/features/enrollment/pages/SolicitudDeIngresoDetalle'), 'SolicitudDeIngresoDetalle');
const ListasDeEspera = lazyPage(() => import('@/features/enrollment/pages/ListasDeEspera'), 'ListasDeEspera');
const ListaDeEsperaDetalle = lazyPage(() => import('@/features/enrollment/pages/ListaDeEsperaDetalle'), 'ListaDeEsperaDetalle');
const ReunionesInformativas = lazyPage(() => import('@/features/enrollment/pages/ReunionesInformativas'), 'ReunionesInformativas');
const PadronAlumnos = lazyPage(() => import('@/features/identity/pages/PadronAlumnos'), 'PadronAlumnos');
import { Navigate } from 'react-router-dom';
import { LegacyWaitlistDetailRedirect } from '@/features/enrollment/components/LegacyWaitlistDetailRedirect';
import { lazyPage } from '@/routes/lazyPage';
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
    { roles: ['preceptor', 'administrativo', 'director'], path: 'alumnos', trail: [['Alumnos']], element: <PadronAlumnos /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'alumnos/:id/inscribir', trail: [['Alumnos', 'alumnos'], ['Legajo', 'alumnos/:id'], ['Inscribir']], element: <InscribirAlumno /> },
    { roles: ['preceptor', 'administrativo'], path: 'solicitudes-de-ingreso', trail: [['Solicitudes de ingreso']], element: <SolicitudesDeIngreso /> },
    { roles: ['preceptor', 'administrativo'], path: 'solicitudes-de-ingreso/:id', trail: PAGE_TRAIL, element: <SolicitudDeIngresoDetalle /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'inscripciones/listas-de-espera', trail: PAGE_TRAIL, element: <ListasDeEspera /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'inscripciones/listas-de-espera/:kind/:id', trail: PAGE_TRAIL, element: <ListaDeEsperaDetalle /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'listas-de-espera', element: <Navigate to="../inscripciones/listas-de-espera" replace /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'listas-de-espera/:kind/:id', element: <LegacyWaitlistDetailRedirect /> },
    { roles: ['alumno'], path: 'mis-cursos', trail: [['Mis cursos']], element: <AlumnoMisCursos /> },
    { roles: ['alumno'], path: 'mis-cursos/:id', trail: HOOK_TRAIL, element: <StudentCourseDetail /> },
    { roles: ['alumno'], path: 'reuniones-informativas', trail: [['Reuniones informativas']], element: <ReunionesInformativas /> },
    { roles: ['alumno'], path: 'mis-carreras', trail: HOOK_TRAIL, element: <AlumnoMisCarreras /> },
    { roles: ['alumno'], path: 'mis-carreras/materias/:id', trail: HOOK_TRAIL, element: <AlumnoMateriaDetalle /> },
    { roles: ['director'], path: 'aprobaciones/excepciones', trail: [['Aprobaciones', 'aprobaciones'], ['Excepciones']], element: <DirectorAprobacionesExcepciones /> },
    { roles: ['director'], path: 'aprobaciones/excepciones/:id', trail: PAGE_TRAIL, element: <DirectorExcepcionDetalle /> },
  ],
};
