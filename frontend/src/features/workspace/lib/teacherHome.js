import { formatearDiaMes, plazoConfiguracionVencido } from '@/lib/comisiones';

export const GRADEBOOK_LOOKBACK_DAYS = 90;
const DAY_IN_MS = 86400000;
const UNSENT_STATUSES = new Set(['DRAFT', 'REJECTED']);

export function unsentConfigs(configs, now = new Date()) {
  return configs.filter((config) => UNSENT_STATUSES.has(config.status) && !(config.termEndDate && now > new Date(config.termEndDate)));
}

export function summarizeUnsentConfigs(configs, now = new Date()) {
  const unsent = unsentConfigs(configs, now);
  const deadlines = unsent.map((config) => config.evaluationConfigDeadline).filter(Boolean).sort();
  const overdue = deadlines.filter(plazoConfiguracionVencido).length;
  return {
    unsent,
    overdue,
    nextDeadline: overdue === 0 && deadlines[0] ? formatearDiaMes(deadlines[0]) : null,
  };
}

export function gradebookSections(sections, now = new Date()) {
  return sections.filter((section) => {
    if (section.termStartDate && new Date(section.termStartDate) > now) return false;
    return !section.termEndDate || now - new Date(section.termEndDate) <= GRADEBOOK_LOOKBACK_DAYS * DAY_IN_MS;
  });
}

export function hasUnpublishedGrades(grid) {
  return (grid?.students ?? []).some((student) =>
    (student.grades ?? []).some((grade) => grade.score !== null && grade.score !== undefined && !grade.published),
  );
}

export function teacherSectionPath(type, sectionId) {
  return type === 'COURSE' ? `/docente/mis-comisiones/${sectionId}?type=COURSE` : `/docente/mis-comisiones/${sectionId}`;
}
