import { http, HttpResponse } from 'msw';
import { UNCOVERED_TARGETS, uncoveredPage } from '@/test/fixtures/preceptorCoverage';
import {
  EMPTY_HOLDER_ASSIGNMENTS,
  HOLDER_ASSIGNMENTS,
  REPLACEMENT_COVERAGES,
  replacementCoverageFromRequest,
} from '@/test/fixtures/preceptorReplacement';
import { errorBody } from '@/test/fixtures/errors';

const API = 'http://localhost:8080';

function filterTargets(targets, params) {
  const status = params.get('status');
  const kind = params.get('kind');
  const search = (params.get('search') ?? '').trim().toLowerCase();
  return targets.filter(
    (target) =>
      (!status || target.status === status) &&
      (!kind || target.kind === kind) &&
      (!search || target.name.toLowerCase().includes(search) || target.context.toLowerCase().includes(search)),
  );
}

function coverageAfterAction(id, phase) {
  const coverage = REPLACEMENT_COVERAGES.find((item) => item.id === Number(id));
  return { ...coverage, phase, closedAt: '2026-12-07T12:00:00Z' };
}

export const preceptorCoverageHandlers = [
  http.get(`${API}/preceptor-coverages`, () => HttpResponse.json(REPLACEMENT_COVERAGES)),
  http.post(`${API}/preceptor-coverages`, async ({ request }) => {
    const body = await request.json().catch(() => null);
    if (!body) return HttpResponse.json(errorBody('VALIDATION_FAILED'), { status: 400 });
    return HttpResponse.json(replacementCoverageFromRequest(body), { status: 201 });
  }),
  http.get(`${API}/preceptor-coverages/holder-assignments`, ({ request }) => {
    const holderPersonId = new URL(request.url).searchParams.get('holderPersonId');
    if (!holderPersonId) return HttpResponse.json(errorBody('VALIDATION_FAILED'), { status: 400 });
    return HttpResponse.json(Number(holderPersonId) === 33 ? EMPTY_HOLDER_ASSIGNMENTS : HOLDER_ASSIGNMENTS);
  }),
  http.post(`${API}/preceptor-coverages/:id/end`, ({ params }) => HttpResponse.json(coverageAfterAction(params.id, 'ENDED_EARLY'))),
  http.post(`${API}/preceptor-coverages/:id/cancel`, ({ params }) => HttpResponse.json(coverageAfterAction(params.id, 'CANCELLED'))),
  http.get(`${API}/preceptor-coverage/uncovered`, ({ request }) => {
    const params = new URL(request.url).searchParams;
    const page = Number(params.get('page') ?? 0);
    const size = Number(params.get('size') ?? 20);
    return HttpResponse.json(uncoveredPage(filterTargets(UNCOVERED_TARGETS, params), { page, size }));
  }),
  http.post(`${API}/preceptor-coverage/reassign`, async ({ request }) => {
    const body = await request.json().catch(() => ({ preceptorId: 0, targets: [] }));
    return HttpResponse.json({
      preceptorId: body.preceptorId,
      reassignedCount: body.targets.length,
      alreadyAssignedCount: 0,
      items: body.targets.map((target) => ({
        kind: target.kind,
        targetId: target.targetId,
        outcome: 'REASSIGNED',
        replacedPersonIds: [],
      })),
    });
  }),
];
