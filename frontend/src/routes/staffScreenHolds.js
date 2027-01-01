const READ_CLOSURE_SHEETS = ['evaluation.read_closure_sheets'];
const ACADEMIC_SETTINGS = ['identity.read_academic_settings'];
const EVALUATION_SETTINGS = ['evaluation.read_evaluation_settings'];
const OFFERING_CYCLE = ['academicstructure.manage_offering_cycle'];
const ENROLLMENT_LISTS = ['enrollment.read_program_enrollments', 'enrollment.read_course_enrollments'];
const MY_SECTIONS = ['academicstructure.read_staff_assignments', 'attendance.read_section'];
const COVERING_SECTION = 'oferta-academica/ciclos/:cycleId/comisiones/:sectionId';
const BILLING_APPROVALS = ['billing.read_authorization_requests'];
const EXCEPTION_APPROVALS = ['certificate.exceptions_approve'];
const EXCEPTION_VIEW = ['certificate.exceptions_view'];

const holding = (codes, paths) => Object.fromEntries(paths.map((path) => [path, codes]));

const COVERING_ANNOUNCEMENT_HOLDS = {
  ...holding(['announcement.create'], [`${COVERING_SECTION}/avisos/nuevo`]),
  ...holding(['announcement.update'], [`${COVERING_SECTION}/avisos/:avisoId/editar`]),
};

const OFFERING_SCREENS = holding(OFFERING_CYCLE, [
  'oferta-academica',
  'oferta-academica/carreras/:programaId',
  'oferta-academica/cursos/:cursoId',
  'oferta-academica/calendario',
]);

const OFFICE_HOLDS = {
  ...holding(READ_CLOSURE_SHEETS, ['mis-comisiones/:sectionId/cierre']),
  ...holding(MY_SECTIONS, ['mis-comisiones']),
  ...OFFERING_SCREENS,
  ...holding(ENROLLMENT_LISTS, ['oferta-academica/ciclos/:cycleId/comisiones/:sectionId/inscriptos']),
  ...holding(['academicstructure.manage_program_cohorts'], ['financiero/anios-lectivos']),
  ...holding(EVALUATION_SETTINGS, ['esquemas-evaluacion', 'revisar-configuracion/:sectionId', 'aprobaciones/configuracion-evaluacion']),
  ...holding(BILLING_APPROVALS, ['aprobaciones/facturacion', 'aprobaciones/facturacion/:id']),
  ...holding(ACADEMIC_SETTINGS, ['ajustes-del-instituto']),
};

export const HELD_STAFF_SCREENS = {
  docente: {
    ...COVERING_ANNOUNCEMENT_HOLDS,
    ...holding(READ_CLOSURE_SHEETS, ['cierre-de-comision/:sectionId']),
    ...holding(ACADEMIC_SETTINGS, ['ajustes-del-instituto']),
  },
  preceptor: {
    ...holding(['announcement.read'], ['mis-comisiones/:sectionId']),
    ...holding(['announcement.create'], ['mis-comisiones/:sectionId/avisos/nuevo']),
    ...holding(['announcement.update'], ['mis-comisiones/:sectionId/avisos/:avisoId/editar']),
    ...holding(READ_CLOSURE_SHEETS, ['mis-comisiones/:sectionId/cierre']),
    ...holding(['attendance.read_section'], ['mis-comisiones']),
    ...holding(['academicstructure.manage_sections'], ['gestion-academica', 'gestion-academica/:id/programa']),
    ...holding(ACADEMIC_SETTINGS, ['ajustes-del-instituto']),
  },
  administrativo: {
    ...OFFICE_HOLDS,
    ...holding(OFFERING_CYCLE, ['oferta-academica/nuevo-ciclo']),
    ...holding(EVALUATION_SETTINGS, [
      'reglas-de-aprobacion',
      'reglas-de-aprobacion/probar',
      'reglas-de-aprobacion/nuevo',
      'reglas-de-aprobacion/:id',
    ]),
  },
  subdirector: {
    ...OFFICE_HOLDS,
    ...holding(['academicstructure.manage_preceptor_coverage'], ['preceptores']),
    ...holding(EXCEPTION_VIEW, ['constancias/excepciones/:id']),
    ...holding(['document.debt-exception.issue'], ['constancias-por-excepcion']),
    ...holding(EXCEPTION_APPROVALS, ['aprobaciones/excepciones-por-reclamo', 'aprobaciones/excepciones-por-reclamo/:id']),
  },
  director: {
    ...COVERING_ANNOUNCEMENT_HOLDS,
    ...holding(['attendance.cover_absent_teacher'], [`${COVERING_SECTION}/asistencia`]),
    ...holding(['attendance.record'], ['tomar-asistencia']),
    ...holding(READ_CLOSURE_SHEETS, ['mis-comisiones/:sectionId/cierre']),
    ...holding(['announcement.read'], ['mis-comisiones/:sectionId']),
    ...holding(['announcement.create'], ['mis-comisiones/:sectionId/avisos/nuevo']),
    ...holding(['announcement.update'], ['mis-comisiones/:sectionId/avisos/:avisoId/editar']),
    ...holding(MY_SECTIONS, ['mis-comisiones']),
    ...holding(['enrollment.read_program_applications'], ['solicitudes-de-ingreso', 'solicitudes-de-ingreso/:id']),
    ...holding(['academicstructure.manage_subjects'], ['gestion-academica/:id']),
    ...holding(BILLING_APPROVALS, ['aprobaciones/:id']),
    ...holding(EXCEPTION_VIEW, ['constancias/excepciones/:id']),
    ...holding(['graduation.read_requests'], ['egresos-por-verificar', 'egresos-por-verificar/:id']),
  },
};
