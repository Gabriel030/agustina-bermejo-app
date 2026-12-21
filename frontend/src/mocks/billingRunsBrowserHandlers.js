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

function cancellationPreviewOf(runId) {
  const cancellable = [
    { invoiceId: 9001, invoiceNumber: 'FA-0001-00009001', outstandingAmount: { amount: 45000, currency: 'ARS' }, skipReason: null },
    { invoiceId: 9002, invoiceNumber: 'FA-0001-00009002', outstandingAmount: { amount: 45000, currency: 'ARS' }, skipReason: null },
  ];
  const skipped = [
    { invoiceId: 9003, invoiceNumber: 'FA-0001-00009003', outstandingAmount: { amount: 0, currency: 'ARS' }, skipReason: 'PAID' },
    { invoiceId: 9004, invoiceNumber: 'FA-0001-00009004', outstandingAmount: { amount: 45000, currency: 'ARS' }, skipReason: 'GATEWAY_COLLECTION' },
  ];
  return {
    previewId: 501,
    monthlyInvoiceRunId: Number(runId),
    expiresAt: '2026-12-20T12:15:00',
    cancellableCount: cancellable.length,
    skippedCount: skipped.length,
    cancellableTotal: { amount: 90000, currency: 'ARS' },
    cancellable,
    skipped,
  };
}

export function billingRunsBrowserHandlers() {
  const runs = buildBillingRuns();
  return [
    http.post(`${API}/monthly-invoice-runs/:runId/cancellation-previews`, ({ params }) => HttpResponse.json(cancellationPreviewOf(params.runId), { status: 201 })),
    http.post(`${API}/monthly-invoice-runs/:runId/cancellations`, async ({ params, request }) => {
      const body = await request.json();
      return HttpResponse.json({
        previewId: body.previewId,
        monthlyInvoiceRunId: Number(params.runId),
        executedAt: '2026-12-20T12:05:00',
        cancelledCount: 2,
        cancelledInvoiceIds: [9001, 9002],
        creditNoteIds: [7001, 7002],
        skippedCount: 2,
        replayed: false,
      });
    }),
    http.get(`${API}/billing-runs`, () => HttpResponse.json(runs)),
    http.get(`${API}/billing-runs/:nightlyRunId/steps/:step/items`, () => HttpResponse.json([])),
  ];
}
