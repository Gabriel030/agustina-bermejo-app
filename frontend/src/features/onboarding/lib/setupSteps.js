import { pagesFor } from '@/routes/roleMenu';

const STAGES = { team: 'Equipo', calendar: 'Calendario', offering: 'Oferta', opening: 'Apertura', optional: 'Opcional' };

const ADMIN_OWNERS = 'ADMIN, Administrativo, Subdirector';
const DESK_OWNERS = 'Administrativo, Subdirector';

const holding = (all, without = []) => ({ all: [all], without });

export const SETUP_STEPS = [
  { id: 'team', title: 'Armá tu equipo', summary: 'Creá a tu Administrativo (y a un Subdirector si querés).', reason: 'Casi todo lo que sigue es pantalla del Administrativo, así que conviene darlo de alta primero.', stage: STAGES.team, owners: 'ADMIN', access: [holding('identity.manage_permission_grid')], goLabel: 'Personal', slug: 'personal' },
  { id: 'holidays', title: 'Feriados del año', summary: 'Cargá los feriados antes de crear el período.', reason: 'Sin al menos 5 feriados del año actual o futuro no se puede crear el período, y los ciclos los piden hasta dentro de dos años.', stage: STAGES.calendar, owners: ADMIN_OWNERS, access: [holding('academicstructure.manage_holidays')], goLabel: 'Feriados', slug: 'feriados', after: ['team'] },
  { id: 'subjects', title: 'Materias aprobadas', summary: 'Creá las materias y pedí su aprobación.', reason: 'Solo una materia aprobada (activa) puede tener comisiones. La aprobación la da el ADMIN.', stage: STAGES.offering, owners: DESK_OWNERS, access: [holding('academicstructure.manage_subjects', ['academicstructure.review_subject'])], note: 'La aprueba el ADMIN', goLabel: 'Carreras y materias', slug: 'gestion-academica' },
  { id: 'program', title: 'Carrera', summary: 'Creá la carrera que vas a dictar.', reason: 'Al crearla nace con un plan de estudios inicial ya activo. Todo lo demás cuelga de la carrera.', stage: STAGES.offering, owners: ADMIN_OWNERS, access: [holding('academicstructure.manage_programs')], goLabel: 'Carreras y materias', slug: 'gestion-academica' },
  { id: 'plan', title: 'Materias en el plan', summary: 'Agregá las materias al plan; a las de 1.er año ponéles año curricular 1.', reason: 'Las comisiones solo admiten materias del plan vigente, y la cohorte no se abre sin comisiones de 1.er año.', stage: STAGES.offering, owners: DESK_OWNERS, access: [holding('academicstructure.manage_programs', ['academicstructure.review_subject'])], goLabel: 'Carreras y materias', slug: 'gestion-academica', after: ['subjects', 'program'] },
  { id: 'people', title: 'Docentes y preceptores', summary: 'Dá de alta al personal docente y a por lo menos un preceptor.', reason: 'La cohorte pide un preceptor responsable desde que se crea, y un ciclo no se envía si hay comisiones sin docente titular.', stage: STAGES.team, owners: ADMIN_OWNERS, access: [holding('identity.create_staff')], goLabel: 'Personal', slug: 'personal', after: ['team'] },
  { id: 'term', title: 'Período lectivo', summary: 'Creá el período del año.', reason: 'Exige los feriados cargados. Es la base de la cohorte y del ciclo.', stage: STAGES.calendar, owners: `Preceptor, ${ADMIN_OWNERS}`, access: [holding('academicstructure.manage_terms')], goLabel: 'Períodos', slug: 'periodos', after: ['holidays'] },
  { id: 'rooms', title: 'Aulas', summary: 'Cargá las aulas. Los turnos ya vienen cargados.', reason: 'Cada comisión de 1.er año necesita horario y aula para poder abrir la cohorte.', stage: STAGES.offering, owners: 'Preceptor, ADMIN, Administrativo', access: [holding('menu.show_preceptor_coverage'), holding('academicstructure.manage_offering_cycle', ['academicstructure.manage_subjects'])], goLabel: 'Aulas', slug: 'aulas', after: ['team'] },
  { id: 'cohort', title: 'Cohorte', summary: 'Creá la cohorte con su preceptor responsable.', reason: 'Necesita carrera, período y al menos un preceptor responsable. Con facturación activa se crea desde una plantilla de facturación.', stage: STAGES.opening, owners: DESK_OWNERS, access: [holding('academicstructure.manage_program_cohorts', ['academicstructure.review_subject'])], goLabel: 'Carreras y materias', slug: 'gestion-academica', after: ['program', 'term', 'people'] },
  { id: 'cycle', title: 'Ciclo y comisiones', summary: 'Armá el ciclo con sus comisiones, horarios y aulas, y enviarlo.', reason: 'Pide período activo, feriados y materias del plan. Un solo ciclo vivo por carrera y período.', stage: STAGES.offering, owners: 'Preceptor', access: [holding('academicstructure.manage_offering_cycle', ['academicstructure.manage_subjects'])], goLabel: 'Ciclos y comisiones', slug: 'oferta-academica', after: ['term', 'plan', 'rooms'] },
  { id: 'approve', title: 'Aprobar el ciclo', summary: 'Revisá y aprobá la oferta.', reason: 'Controla choques de aula y de docente. Hasta que se aprueba, la cohorte no puede abrirse.', stage: STAGES.opening, owners: 'ADMIN', access: [holding('academicstructure.review_offering_cycle')], goLabel: 'Aprobaciones', slug: 'aprobaciones', after: ['cycle'] },
  { id: 'eval', title: 'Evaluación de cada comisión', summary: 'El docente envía el esquema de evaluación y el ADMIN lo aprueba.', reason: 'Sin evaluación aprobada en cada comisión de 1.er año no se puede abrir la cohorte.', stage: STAGES.opening, owners: 'ADMIN', access: [holding('menu.show_evaluation_schemes')], note: 'La envía el docente', goLabel: 'Aprobaciones', slug: 'aprobaciones', after: ['approve'] },
  { id: 'prec', title: 'Preceptor en cada comisión', summary: 'Asigná un preceptor a cada comisión.', reason: 'La cohorte no se abre mientras haya comisiones sin preceptor.', stage: STAGES.opening, owners: 'ADMIN, Administrativo', access: [holding('menu.show_preceptor_coverage')], goLabel: 'Cobertura de preceptores', slug: 'preceptores', after: ['cycle'] },
  { id: 'open', title: 'Abrir la cohorte', summary: 'Revisá el checklist «Para abrir» y abrila.', reason: 'Con la cohorte abierta se habilita la inscripción desde la fecha de admisión.', stage: STAGES.opening, owners: DESK_OWNERS, access: [holding('academicstructure.manage_program_cohorts', ['academicstructure.review_subject'])], goLabel: 'Carreras y materias', slug: 'gestion-academica', after: ['cohort', 'approve', 'eval', 'prec'] },
  { id: 'import', title: 'Importar datos históricos', summary: 'Solo si tu instituto ya venía funcionando: traé personas, carreras, notas y asistencias desde planillas.', reason: 'Es un camino aparte y exige la facturación apagada. No carga feriados ni da acceso a las cuentas, y después igual hay que abrir cohortes nuevas.', stage: STAGES.optional, owners: 'ADMIN', access: [holding('dataimport.create')], optional: true, goLabel: 'Importar datos', slug: 'importacion-inicial' },
];

export const GUIDED_PERMISSION = 'onboarding.read_setup_status';

const AUTO_OPEN_PERMISSION = 'identity.create_staff';

export function canSeePrimerosPasos(permissionCodes) {
  return permissionCodes?.has(GUIDED_PERMISSION) ?? false;
}

export function autoOpensPrimerosPasos(permissionCodes) {
  return canSeePrimerosPasos(permissionCodes) && permissionCodes.has(AUTO_OPEN_PERMISSION);
}

export function isOwnStep(step, permissionCodes) {
  return step.access.some(
    ({ all, without }) => all.every((code) => permissionCodes?.has(code)) && !without.some((code) => permissionCodes?.has(code)),
  );
}

export function stepsFor(permissionCodes, { onlyMine }) {
  return onlyMine ? SETUP_STEPS.filter((step) => isOwnStep(step, permissionCodes)) : SETUP_STEPS;
}

export function stepRoute(step, role, permissionCodes) {
  const hasScreen = isOwnStep(step, permissionCodes) && pagesFor(role).includes(step.slug);
  return hasScreen ? `/${step.slug}` : null;
}

export function pendingPrerequisites(step, doneIds) {
  return step.after?.filter((id) => !doneIds.has(id)).map((id) => SETUP_STEPS.find((other) => other.id === id).title) ?? [];
}

export function progressOf(statusSteps) {
  const required = SETUP_STEPS.filter((step) => !step.optional);
  const doneIds = new Set(statusSteps.filter((step) => step.done).map((step) => step.id));
  const done = required.filter((step) => doneIds.has(step.id)).length;
  return { done, total: required.length, percent: Math.round((done / required.length) * 100) };
}
