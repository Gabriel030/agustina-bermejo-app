import { useMisComisiones, useTeachingSectionProgress } from '@/features/evaluation';
import { useComisionesDictadas } from '@/features/academic-structure';
import { plazoConfiguracionVencido } from '@/lib/comisiones';
import { oldestAgeDays, toCard } from '@/features/workspace/lib/homeCards';
import { classesToday } from '@/features/workspace/lib/todayClasses';

const UNSENT_STATUS = 'DRAFT';
const COURSE_KIND = 'COURSE';
const SECTIONS_PATH = '/mis-comisiones';
const ATTENDANCE_PATH = '/tomar-asistencia';
const PRIORITY = { overdueConfig: 1, unpublishedGrades: 2, unsentConfig: 4, todayAttendance: 5 };
const SECTIONS_LINK_LABEL = 'Ver comisiones';

function unsentCard(configs) {
  const definition = {
    id: 'unsentConfigs',
    title: 'Evaluaciones sin enviar',
    icon: 'clip',
    to: SECTIONS_PATH,
    unit: 'comisiones',
    support: 'Enviá la evaluación de cada comisión a Dirección antes del plazo.',
    linkLabel: SECTIONS_LINK_LABEL,
    showWhenClear: true,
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
    title: 'Notas sin publicar',
    icon: 'clip',
    to: SECTIONS_PATH,
    unit: 'comisiones',
    support: 'Publicá las notas cargadas para que los alumnos las vean.',
    linkLabel: SECTIONS_LINK_LABEL,
    showWhenClear: true,
    tip: 'Comisiones con notas cargadas que los alumnos todavía no ven.',
  };
  return toCard(definition, [progress], () => {
    const pending = (progress.data ?? []).filter((section) => section.unpublishedGradeCount > 0);
    return { count: pending.length, priority: PRIORITY.unpublishedGrades, ageDays: null, tone: 'warning' };
  });
}

function todayAttendanceCard(sections) {
  const definition = {
    id: 'todayAttendance',
    title: 'Asistencia de hoy',
    icon: 'userCheck',
    to: ATTENDANCE_PATH,
    unit: 'clases hoy',
    support: 'Pasá lista en las clases del día.',
    linkLabel: 'Pasar lista',
    showWhenClear: true,
    tip: 'Clases que tenés hoy en tus comisiones. Si no hay ninguna, no tenés asistencia para tomar.',
  };
  return toCard(definition, [sections], () => {
    const today = classesToday(sections.data ?? []);
    return {
      count: today.length,
      priority: PRIORITY.todayAttendance,
      ageDays: null,
      tone: 'warning',
      foot: today[0] ? `Próxima: ${today[0].startTime} · ${today[0].sectionName}` : null,
    };
  });
}

export function useUnsentConfigsCards() {
  const configs = useMisComisiones();
  return [unsentCard(configs)];
}

export function useUnpublishedGradesCards() {
  const progress = useTeachingSectionProgress();
  return [unpublishedGradesCard(progress)];
}

export function useTodayAttendanceCards() {
  const sections = useComisionesDictadas();
  return [todayAttendanceCard(sections)];
}
