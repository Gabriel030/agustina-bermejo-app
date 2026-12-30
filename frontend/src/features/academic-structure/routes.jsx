import { lazyPage } from '@/routes/lazyPage';
import { ApprovalsTypeRedirect } from '@/features/workspace/components/ApprovalsTypeRedirect';
import { PAGE_TRAIL } from '@/routes/trails';
const AdministrativoSubjects = lazyPage(() => import('@/features/academic-structure/pages/AdministrativoSubjects'), 'AdministrativoSubjects');
const AdministrativoEvaluationAssignment = lazyPage(() => import('@/features/academic-structure/pages/AdministrativoEvaluationAssignment'), 'AdministrativoEvaluationAssignment');
const AdministrativoSubjectWizard = lazyPage(() => import('@/features/academic-structure/pages/AdministrativoSubjectWizard'), 'AdministrativoSubjectWizard');
const CarreraWizard = lazyPage(() => import('@/features/academic-structure/pages/CarreraWizard'), 'CarreraWizard');
const DirectorAniosLectivos = lazyPage(() => import('@/features/academic-structure/pages/DirectorAniosLectivos'), 'DirectorAniosLectivos');
const CarreraDetalle = lazyPage(() => import('@/features/academic-structure/pages/CarreraDetalle'), 'CarreraDetalle');
const CarreraEditarDatos = lazyPage(() => import('@/features/academic-structure/pages/CarreraEditarDatos'), 'CarreraEditarDatos');
const CursoWizard = lazyPage(() => import('@/features/academic-structure/pages/CursoWizard'), 'CursoWizard');
const CursoDetalle = lazyPage(() => import('@/features/academic-structure/pages/CursoDetalle'), 'CursoDetalle');
const CursoEditarDatos = lazyPage(() => import('@/features/academic-structure/pages/CursoEditarDatos'), 'CursoEditarDatos');
const DirectorAcademicManagement = lazyPage(() => import('@/features/academic-structure/pages/DirectorAcademicManagement'), 'DirectorAcademicManagement');
const PreceptorOfertaAcademica = lazyPage(() => import('@/features/academic-structure/pages/PreceptorOfertaAcademica'), 'PreceptorOfertaAcademica');
const PreceptorDetalleCarrera = lazyPage(() => import('@/features/academic-structure/pages/PreceptorDetalleCarrera'), 'PreceptorDetalleCarrera');
const PreceptorDetalleCurso = lazyPage(() => import('@/features/academic-structure/pages/PreceptorDetalleCurso'), 'PreceptorDetalleCurso');
const PreceptorCalendario = lazyPage(() => import('@/features/academic-structure/pages/PreceptorCalendario'), 'PreceptorCalendario');
const PreceptorPeriodos = lazyPage(() => import('@/features/academic-structure/pages/PreceptorPeriodos'), 'PreceptorPeriodos');
const PreceptorPeriodoForm = lazyPage(() => import('@/features/academic-structure/pages/PreceptorPeriodoForm'), 'PreceptorPeriodoForm');
const AdministrativoHolidays = lazyPage(() => import('@/features/academic-structure/pages/AdministrativoHolidays'), 'AdministrativoHolidays');
const PreceptorNuevoCiclo = lazyPage(() => import('@/features/academic-structure/pages/PreceptorNuevoCiclo'), 'PreceptorNuevoCiclo');
const DirectorOfertaCicloDetalle = lazyPage(() => import('@/features/academic-structure/pages/DirectorOfertaCicloDetalle'), 'DirectorOfertaCicloDetalle');
const Classrooms = lazyPage(() => import('@/features/academic-structure/pages/Classrooms'), 'Classrooms');
const Shifts = lazyPage(() => import('@/features/academic-structure/pages/Shifts'), 'Shifts');
const PreceptorCoverage = lazyPage(() => import('@/features/academic-structure/pages/PreceptorCoverage'), 'PreceptorCoverage');
const ResolutionPlanPage = lazyPage(() => import('@/features/academic-structure/pages/ResolutionPlanPage'), 'ResolutionPlanPage');
const SubjectSyllabusPage = lazyPage(() => import('@/features/academic-structure/pages/SubjectSyllabusPage'), 'SubjectSyllabusPage');
const CourseSubjectSyllabusPage = lazyPage(() => import('@/features/academic-structure/pages/CourseSubjectSyllabusPage'), 'CourseSubjectSyllabusPage');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['director'], path: 'aprobaciones/oferta-academica', anyOf: ['academicstructure.review_offering_cycle', 'academicstructure.review_section_modification', 'academicstructure.review_subject'], trail: PAGE_TRAIL, element: <ApprovalsTypeRedirect type="oferta-academica" /> },
    { roles: ['director'], path: 'aprobaciones/oferta-academica/:id', anyOf: ['academicstructure.review_offering_cycle', 'academicstructure.review_section_modification', 'academicstructure.review_subject'], trail: PAGE_TRAIL, element: <DirectorOfertaCicloDetalle /> },
    { roles: ['administrativo'], path: 'gestion-academica', anyOf: ['academicstructure.manage_subjects', 'academicstructure.manage_programs', 'academicstructure.manage_courses', 'academicstructure.manage_sections'], trail: [['Gestión académica']], element: <AdministrativoSubjects /> },
    { roles: ['administrativo', 'director'], path: 'gestion-academica/nueva', permission: 'academicstructure.manage_subjects', trail: PAGE_TRAIL, element: <AdministrativoSubjectWizard /> },
    { roles: ['administrativo', 'director'], path: 'gestion-academica/asignar-evaluacion', anyOf: ['academicstructure.assign_subject_evaluation_scheme', 'academicstructure.manage_subjects'], trail: [['Gestión académica', 'gestion-academica'], ['Asignar evaluación']], element: <AdministrativoEvaluationAssignment /> },
    { roles: ['administrativo'], path: 'gestion-academica/:id', permission: 'academicstructure.manage_subjects', trail: PAGE_TRAIL, element: <AdministrativoSubjectWizard /> },
    { roles: ['director'], path: 'gestion-academica/:id/programa', anyOf: ['academicstructure.manage_subjects', 'academicstructure.manage_programs', 'academicstructure.manage_courses', 'academicstructure.manage_sections'], trail: [['Gestión académica', 'gestion-academica'], ['Programa de la materia']], element: <SubjectSyllabusPage /> },
    { roles: ['administrativo'], path: 'gestion-academica/:id/programa', permission: 'academicstructure.manage_subjects', trail: [['Gestión académica', 'gestion-academica'], ['Programa de la materia']], element: <SubjectSyllabusPage /> },
    { roles: ['administrativo', 'director'], path: 'gestion-academica/carreras/nueva', permission: 'academicstructure.manage_programs', trail: PAGE_TRAIL, element: <CarreraWizard /> },
    { roles: ['administrativo', 'director'], path: 'gestion-academica/carreras/:id', permission: 'academicstructure.manage_programs', trail: PAGE_TRAIL, element: <CarreraDetalle /> },
    { roles: ['administrativo', 'director'], path: 'gestion-academica/carreras/:id/editar', permission: 'academicstructure.manage_programs', trail: PAGE_TRAIL, element: <CarreraEditarDatos /> },
    { roles: ['administrativo', 'director'], path: 'gestion-academica/cursos/nueva', permission: 'academicstructure.manage_courses', trail: PAGE_TRAIL, element: <CursoWizard /> },
    { roles: ['administrativo'], path: 'gestion-academica/cursos/:id', permission: 'academicstructure.manage_courses', trail: PAGE_TRAIL, element: <CursoDetalle /> },
    { roles: ['administrativo'], path: 'gestion-academica/cursos/:courseId/modulos/:courseSubjectId/programa', permission: 'academicstructure.manage_subjects', trail: [['Gestión académica', 'gestion-academica'], ['Programa del módulo']], element: <CourseSubjectSyllabusPage /> },
    { roles: ['administrativo', 'director'], path: 'gestion-academica/cursos/:id/editar', permission: 'academicstructure.manage_courses', trail: PAGE_TRAIL, element: <CursoEditarDatos /> },
    { roles: ['administrativo', 'director'], path: 'feriados', permission: 'academicstructure.manage_holidays', trail: [['Feriados']], element: <AdministrativoHolidays /> },
    { roles: ['director'], path: 'gestion-academica', anyOf: ['academicstructure.manage_subjects', 'academicstructure.manage_programs', 'academicstructure.manage_courses', 'academicstructure.manage_sections'], trail: [['Gestión académica']], element: <DirectorAcademicManagement /> },
    { roles: ['director'], path: 'financiero/anios-lectivos', permission: 'academicstructure.manage_program_cohorts', module: 'billing', trail: [['Financiero', 'financiero'], ['Años lectivos']], element: <DirectorAniosLectivos /> },
    { roles: ['director', 'administrativo'], path: 'preceptores', permission: 'academicstructure.manage_preceptor_coverage', trail: [['Preceptores']], element: <PreceptorCoverage />, excludeSubdirector: true },
    { roles: ['preceptor', 'director'], path: 'oferta-academica', permission: 'academicstructure.manage_offering_cycle', trail: [['Oferta académica']], element: <PreceptorOfertaAcademica /> },
    { roles: ['preceptor', 'director'], path: 'oferta-academica/carreras/:programaId', permission: 'academicstructure.manage_offering_cycle', trail: PAGE_TRAIL, element: <PreceptorDetalleCarrera /> },
    { roles: ['preceptor', 'director'], path: 'oferta-academica/cursos/:cursoId', permission: 'academicstructure.manage_offering_cycle', trail: PAGE_TRAIL, element: <PreceptorDetalleCurso /> },
    { roles: ['preceptor', 'director'], path: 'oferta-academica/calendario', permission: 'academicstructure.manage_offering_cycle', trail: PAGE_TRAIL, element: <PreceptorCalendario /> },
    { roles: ['preceptor'], path: 'oferta-academica/nuevo-ciclo', permission: 'academicstructure.manage_offering_cycle', trail: PAGE_TRAIL, element: <PreceptorNuevoCiclo /> },
    { roles: ['administrativo', 'director'], path: 'gestion-academica/planes/:planId/resolucion', permission: 'academicstructure.resolution_view', trail: [['Gestión académica', 'gestion-academica'], ['Resolución y mapeo del plan']], element: <ResolutionPlanPage /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'aulas', permission: 'academicstructure.manage_classrooms', trail: [['Aulas']], element: <Classrooms /> },
    { roles: ['director'], path: 'turnos', permission: 'academicstructure.manage_shift_ranges', trail: [['Turnos']], element: <Shifts /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'periodos', permission: 'academicstructure.manage_terms', trail: [['Períodos']], element: <PreceptorPeriodos /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'periodos/nuevo', permission: 'academicstructure.manage_terms', trail: PAGE_TRAIL, element: <PreceptorPeriodoForm /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'periodos/:termId/editar', permission: 'academicstructure.manage_terms', trail: PAGE_TRAIL, element: <PreceptorPeriodoForm /> },
  ],
};
