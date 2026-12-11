import { useMisComisiones, useMesas } from '@/features/evaluation';
import { formatearFecha, plazoConfiguracionVencido } from '@/lib/comisiones';
import { oldestAgeDays, toCard, upcomingBoards } from '@/features/workspace/lib/homeCards';

const UNSENT_STATUS = 'DRAFT';
const COURSE_KIND = 'COURSE';
const SECTIONS_PATH = '/docente/mis-comisiones';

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
      ageDays: oldestAgeDays(overdue.map((config) => config.evaluationConfigDeadline)),
      tone: overdue.length > 0 ? 'danger' : 'warning',
      foot: overdue.length > 0 ? `Fuera de plazo: ${overdue.length}` : null,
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
  const boards = useMesas('SCHEDULED');
  return [unsentCard(configs), boardsCard(boards)];
}
