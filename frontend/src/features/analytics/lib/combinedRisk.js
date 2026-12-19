export const COMBINED_RISK_PAGE_SIZE = 20;

export const COMBINED_RISK_SIGNAL_LABELS = {
  ATTENDANCE: 'Inasistencias',
  FAILED_SUBJECTS: 'Materias desaprobadas',
  NO_ACTIVITY: 'Sin actividad en 30 días',
  OVERDUE_DEBT: 'Cuotas vencidas',
};

export function combinedRiskQuery({ programId, page = 1 } = {}) {
  const params = new URLSearchParams();
  if (programId) params.set('programId', programId);
  params.set('page', String(Math.max(0, page - 1)));
  params.set('size', String(COMBINED_RISK_PAGE_SIZE));
  return params.toString();
}

export function combinedRiskSignalLabel(signal) {
  return COMBINED_RISK_SIGNAL_LABELS[signal] ?? signal;
}

export function combinedRiskStudentLabel(item) {
  return `${item.lastName}, ${item.firstName}`;
}

export function readCombinedRiskPage(searchParams) {
  const page = Number(searchParams.get('page'));
  return { programId: searchParams.get('programId') ?? '', page: Number.isInteger(page) && page > 0 ? page : 1 };
}

export function writeCombinedRiskPage({ programId, page }) {
  const params = new URLSearchParams();
  if (programId) params.set('programId', programId);
  if (page > 1) params.set('page', String(page));
  return params;
}
