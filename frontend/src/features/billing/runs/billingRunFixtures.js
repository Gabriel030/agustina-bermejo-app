export function step(overrides) {
  return {
    id: 1,
    step: 'GATEWAY_SYNC',
    status: 'COMPLETED',
    candidates: 3,
    processed: 3,
    skipped: 0,
    failed: 0,
    notApplicableCode: null,
    startedAt: '2026-10-28T03:00:10',
    finishedAt: '2026-10-28T03:00:20',
    ...overrides,
  };
}

export function night(overrides) {
  return {
    id: 10,
    businessDate: '2026-10-28',
    status: 'COMPLETED',
    trigger: 'SCHEDULED',
    durationSeconds: 252,
    failedSteps: 0,
    stepsWithErrors: 0,
    startedAt: '2026-10-28T03:00:00',
    finishedAt: '2026-10-28T03:04:12',
    steps: [step({ id: 1 })],
    ...overrides,
  };
}

export const failingNight = night({
  id: 11,
  businessDate: '2026-10-27',
  status: 'COMPLETED_WITH_ERRORS',
  durationSeconds: 280,
  stepsWithErrors: 1,
  steps: [
    step({ id: 2, step: 'ACCOUNT_CONSISTENCY', status: 'COMPLETED_WITH_ERRORS', candidates: 1204, processed: 1203, skipped: 0, failed: 1 }),
    step({ id: 3, step: 'GATEWAY_SYNC', status: 'NOT_APPLICABLE', candidates: 0, processed: 0, notApplicableCode: 'GATEWAY_DISABLED' }),
    step({ id: 4, step: 'ANNUAL_UPFRONT_EXPIRY', status: 'COMPLETED', candidates: 2, processed: 2, skipped: 0, failed: 0 }),
  ],
});

export const heldAccountItem = {
  id: 90,
  status: 'FAILED',
  subjectType: 'CURRENT_ACCOUNT',
  subjectId: 77,
  decisionCode: 'INCONSISTENT_ACCOUNT',
  errorCode: '',
  message: 'La cuenta del alumno no cierra: queda fuera de este paso hasta que se revise',
};
