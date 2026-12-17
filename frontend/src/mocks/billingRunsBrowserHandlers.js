import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';
const RUN_COUNT = 31;

function dayOf(index) {
  return String(Math.max(1, 14 - Math.floor(index * 0.5))).padStart(2, '0');
}

function statusOf(index) {
  if (index === 0) return 'RUNNING';
  if (index === 1 || index === 3) return 'COMPLETED_WITH_ERRORS';
  return 'COMPLETED';
}

function stepsOf(runId, day, failed) {
  const startedAt = `2026-12-${day}T03:00:10`;
  return [
    { id: runId * 10 + 1, step: 'ACCOUNT_CONSISTENCY', status: failed ? 'COMPLETED_WITH_ERRORS' : 'COMPLETED', candidates: 412, processed: 412 - failed, skipped: 0, failed, notApplicableCode: null, startedAt, finishedAt: startedAt },
    { id: runId * 10 + 2, step: 'GATEWAY_SYNC', status: 'NOT_APPLICABLE', candidates: 0, processed: 0, skipped: 0, failed: 0, notApplicableCode: 'GATEWAY_DISABLED', startedAt, finishedAt: startedAt },
    { id: runId * 10 + 3, step: 'COLLECTION_REMINDER_PLANNING', status: 'COMPLETED', candidates: 17, processed: 17, skipped: 0, failed: 0, notApplicableCode: null, startedAt, finishedAt: startedAt },
  ];
}

function buildBillingRuns() {
  return Array.from({ length: RUN_COUNT }, (_, index) => {
    const id = RUN_COUNT - index;
    const day = dayOf(index);
    const status = statusOf(index);
    const failed = status === 'COMPLETED_WITH_ERRORS' ? 4 : 0;
    return {
      id,
      businessDate: `2026-12-${day}`,
      status,
      trigger: index === 0 ? 'MANUAL' : 'SCHEDULED',
      durationSeconds: index === 0 ? null : index % 2 ? 480 : 840,
      failedSteps: 0,
      stepsWithErrors: failed > 0 ? 1 : 0,
      startedAt: `2026-12-${day}T03:00:00`,
      finishedAt: index === 0 ? null : `2026-12-${day}T03:08:00`,
      steps: stepsOf(id, day, failed),
    };
  });
}

export function billingRunsBrowserHandlers() {
  const runs = buildBillingRuns();
  return [
    http.get(`${API}/billing-runs`, () => HttpResponse.json(runs)),
    http.get(`${API}/billing-runs/:nightlyRunId/steps/:step/items`, () => HttpResponse.json([])),
  ];
}
