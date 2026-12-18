export const SUBJECT_STATUS_CONFIG = {
  ACTIVE: { label: 'Activa', tone: 'success' },
  PENDING_APPROVAL: { label: 'Pendiente de aprobación', tone: 'warning' },
  REJECTED: { label: 'Rechazada', tone: 'danger' },
  DRAFT: { label: 'Borrador', tone: 'neutral' },
  INACTIVE: { label: 'Inactiva', tone: 'neutral' },
};

export const NO_PROGRAM_LABEL = 'Sin carrera';

export const REGIME_LABELS = {
  PROMOTIONAL: 'Promocional',
  FINAL_REQUIRED: 'Final obligatorio',
  NO_FINAL: 'Sin final',
  UNDEFINED: 'Sin definir',
};

export function regimeOf(scheme) {
  if (!scheme) return 'UNDEFINED';
  if (scheme.promotionMinGrade != null) return 'PROMOTIONAL';
  return scheme.hasFinal ? 'FINAL_REQUIRED' : 'NO_FINAL';
}

export function statusLabelOf(status) {
  return SUBJECT_STATUS_CONFIG[status]?.label ?? status;
}

export function buildSubjectBankRows({ subjects, programs, programSubjectsByProgramId, activeSectionCounts, schemes }) {
  const programNameById = Object.fromEntries((programs ?? []).map((program) => [program.id, program.name]));
  const programNamesBySubjectId = new Map();
  Object.entries(programSubjectsByProgramId ?? {}).forEach(([programId, links]) => {
    (links ?? []).forEach((link) => {
      const names = programNamesBySubjectId.get(link.subjectId) ?? new Set();
      if (programNameById[programId]) names.add(programNameById[programId]);
      programNamesBySubjectId.set(link.subjectId, names);
    });
  });
  const schemeById = Object.fromEntries((schemes ?? []).map((scheme) => [scheme.id, scheme]));
  return (subjects ?? []).map((subject) => {
    const programNames = [...(programNamesBySubjectId.get(subject.id) ?? [])].sort((a, b) => a.localeCompare(b));
    const regime = regimeOf(subject.evaluationSchemeId == null ? null : schemeById[subject.evaluationSchemeId]);
    return {
      id: subject.id,
      code: subject.code,
      name: subject.name,
      status: subject.status,
      statusLabel: statusLabelOf(subject.status),
      rejectionReason: subject.rejectionReason,
      programLabel: programNames.length ? programNames.join(', ') : NO_PROGRAM_LABEL,
      hasProgram: programNames.length > 0,
      regimeLabel: REGIME_LABELS[regime],
      hours: (subject.weeklyHours ?? 0) + (subject.weeklyHoursLab ?? 0),
      sectionCount: activeSectionCounts?.[subject.id] ?? null,
    };
  });
}

export function summarizeCohorts(cohortsByProgramId) {
  const cohorts = Object.values(cohortsByProgramId ?? {}).flat();
  const years = cohorts
    .map((cohort) => (cohort.admissionStart ? new Date(cohort.admissionStart).getFullYear() : null))
    .filter((year) => year !== null && !Number.isNaN(year));
  return { count: cohorts.length, sinceYear: years.length ? Math.min(...years) : null };
}
