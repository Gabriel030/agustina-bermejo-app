import { formatDecimal } from '@/lib/formatNumber';

export const COHORT_RETENTION_OUTCOMES = [
  { key: 'graduated', label: 'Egresaron' },
  { key: 'active', label: 'Siguen cursando' },
  { key: 'otherWithdrawn', label: 'Otra baja' },
  { key: 'droppedOut', label: 'Desertaron' },
];

export function cohortRetentionQuery({ programId } = {}) {
  const params = new URLSearchParams();
  if (programId) params.set('programId', programId);
  return params.toString();
}

export function cohortLabel(cohort) {
  return cohort.cohortCode;
}

export function cohortRetentionRows(cohorts) {
  return [...cohorts].reverse().map((cohort) => ({ label: cohortLabel(cohort), retention: cohort.retentionPercent }));
}

export function cohortOutcomeRows(cohorts) {
  return [...cohorts].reverse().map((cohort) => ({
    label: cohortLabel(cohort),
    graduated: cohort.graduated,
    active: cohort.active,
    otherWithdrawn: cohort.otherWithdrawn,
    droppedOut: cohort.droppedOut,
  }));
}

export function cohortRetentionTotals(cohorts) {
  const enrolled = cohorts.reduce((sum, cohort) => sum + cohort.enrolled, 0);
  const droppedOut = cohorts.reduce((sum, cohort) => sum + cohort.droppedOut, 0);
  const graduated = cohorts.reduce((sum, cohort) => sum + cohort.graduated, 0);
  const retention = enrolled === 0 ? null : Math.round(((enrolled - droppedOut) / enrolled) * 1000) / 10;
  return { enrolled, droppedOut, graduated, retention };
}

export function formatRetention(points) {
  return points == null ? '–' : `${formatDecimal(points)} %`;
}
