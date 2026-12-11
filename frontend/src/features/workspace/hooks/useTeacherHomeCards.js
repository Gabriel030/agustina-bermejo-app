import { useQueries } from '@tanstack/react-query';
import { useComisionesDictadas } from '@/features/academic-structure';
import { teacherGradeGridQuery, useMisComisiones, sectionConfigSectionId } from '@/features/evaluation';
import { toCard } from '@/features/workspace/lib/homeCards';
import { gradebookSections, hasUnpublishedGrades, summarizeUnsentConfigs, teacherSectionPath } from '@/features/workspace/lib/teacherHome';

const SECTIONS_PATH = '/docente/mis-comisiones';

function configsCard(query) {
  const summary = query.data ? summarizeUnsentConfigs(query.data) : { unsent: [], overdue: 0, nextDeadline: null };
  const [only] = summary.unsent;
  const definition = {
    id: 'unsentConfigs',
    title: 'Evaluaciones sin enviar',
    icon: summary.overdue ? 'alert' : 'file',
    to: summary.unsent.length === 1 ? teacherSectionPath('PROGRAM', sectionConfigSectionId(only)) : SECTIONS_PATH,
    unit: 'pendientes',
    tip: 'Configuraciones de evaluación que todavía no enviaste a aprobación, o que te devolvieron.',
    priority: summary.overdue ? 0 : 2,
  };
  return toCard(definition, [query], () => ({
    count: summary.unsent.length,
    ageDays: null,
    tone: summary.overdue ? 'danger' : 'warning',
    foot: summary.overdue ? 'Fuera de plazo' : summary.nextDeadline && `Vence el ${summary.nextDeadline}`,
  }));
}

function unpublishedCard(sectionsQuery, sections, gridQueries) {
  const unpublished = sections.filter((section, index) => hasUnpublishedGrades(gridQueries[index]?.data));
  const [only] = unpublished;
  return toCard(
    {
      id: 'unpublishedGrades',
      title: 'Notas sin publicar',
      icon: 'clip',
      to: unpublished.length === 1 ? teacherSectionPath(only.type, only.id) : SECTIONS_PATH,
      unit: unpublished.length === 1 ? 'comisión' : 'comisiones',
      tip: 'Comisiones con notas cargadas que tus alumnos todavía no ven.',
      priority: 1,
    },
    [sectionsQuery, ...gridQueries],
    () => ({ count: unpublished.length, ageDays: null, tone: 'warning', foot: 'Los alumnos todavía no las ven' }),
  );
}

export function useTeacherHomeCards() {
  const configs = useMisComisiones();
  const sectionsQuery = useComisionesDictadas();
  const sections = gradebookSections(sectionsQuery.data ?? []);
  const grids = useQueries({ queries: sections.map((section) => teacherGradeGridQuery(section.id, section.type)) });

  return [configsCard(configs), unpublishedCard(sectionsQuery, sections, grids)];
}
