import { useMisComisiones, useMesas, useTeachingSectionProgress } from '@/features/evaluation';
import { formatearFecha, plazoConfiguracionVencido } from '@/lib/comisiones';
import { oldestAgeDays, toCard, upcomingBoards } from '@/features/workspace/lib/homeCards';

const UNSENT_STATUS = 'DRAFT';
const COURSE_KIND = 'COURSE';
const SECTIONS_PATH = '/docente/mis-comisiones';
const ATTENDANCE_PATH = '/docente/tomar-asistencia';
const PRIORITY = { overdueConfig: 1, unpublishedGrades: 2, untakenAttendance: 3, unsentConfig: 4 };

function unsentCard(configs) {
  const definition = {
    id: 'unsentConfigs',
    title: 'Evaluaciones sin enviar a aprobación',
    icon: 'clip',
    to: SECTIONS_PATH,
    unit: 'comisiones',
    tip: 'Comisiones cuya configuración de evaluación sigue en borrador. Las vencidas van primero.',
  };
  return toCard(definition, [configs], () => {
    const unsent = (configs.data ?? []).filter((config) => config.status === UNSENT_STATUS && config.sectionKind !== COURSE_KIND);
    const overdue = unsent.filter((config) => config.evaluationConfigDeadline && plazoConfiguracionVencido(config.evaluationConfigDeadline));
    return {
      count: unsent.length,
      priority: overdue.length > 0 ? PRIORITY.overdueConfig : PRIORITY.unsentConfig,
      ageDays: oldestAgeDays(overdue.map((config) => config.evaluationConfigDeadline)),
      tone: overdue.length > 0 ? 'danger' : 'warning',
      foot: overdue.length > 0 ? `Fuera de plazo: ${overdue.length}` : null,
    };
  });
}

function unpublishedGradesCard(progress) {
  const definition = {
    id: 'unpublishedGrades',
    title: 'Comisiones con notas sin publicar',
    icon: 'clip',
    to: SECTIONS_PATH,
    unit: 'comisiones',
    tip: 'Comisiones con notas cargadas que los alumnos todavía no ven.',
  };
  return toCard(definition, [progress], () => {
    const pending = (progress.data ?? []).filter((section) => section.unpublishedGradeCount > 0);
    return { count: pending.length, priority: PRIORITY.unpublishedGrades, ageDays: null, tone: 'warning' };
  });
}

function untakenAttendanceCard(progress) {
  const definition = {
    id: 'untakenAttendance',
    title: 'Asistencia sin tomar',
    icon: 'userCheck',
    to: ATTENDANCE_PATH,
    unit: 'comisiones',
    tip: 'Comisiones con una clase reciente sin asistencia cargada.',
  };
  return toCard(definition, [progress], () => {
    const pending = (progress.data ?? []).filter((section) => section.lastUntakenClassDate);
    return {
      count: pending.length,
      priority: PRIORITY.untakenAttendance,
      ageDays: oldestAgeDays(pending.map((section) => section.lastUntakenClassDate)),
    };
  });
}

function boardsCard(boards) {
  const definition = {
    id: 'boards',
    title: 'Mesas de examen',
    icon: 'calendar',
    to: '/docente/mesas-de-examen',
    unit: 'esta semana',
    agenda: true,
    tip: 'Mesas de examen que integrás, programadas para los próximos 7 días.',
  };
  return toCard(definition, [boards], () => {
    const upcoming = upcomingBoards(boards.data ?? []);
    return { count: upcoming.length, ageDays: null, foot: upcoming[0] ? `Próxima: ${formatearFecha(upcoming[0].examDate)}` : null, tone: 'warning' };
  });
}

export function useTeacherHomeCards() {
  const configs = useMisComisiones();
  const progress = useTeachingSectionProgress();
  const boards = useMesas('SCHEDULED');
  return [unsentCard(configs), unpublishedGradesCard(progress), untakenAttendanceCard(progress), boardsCard(boards)];
}
