import { http, HttpResponse } from 'msw';
import { UNCOVERED_TARGETS, uncoveredPage } from '@/test/fixtures/preceptorCoverage';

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

export const preceptorCoverageHandlers = [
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
