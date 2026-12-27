import { http, HttpResponse } from 'msw';
import { withContract } from '@/test/contract/withContract';
import { errorBody } from '@/test/fixtures/errors';
import { platformInstanceHealth, platformInstanceMetricSeries, platformInstanceRoutes, platformOverview } from '@/test/fixtures/platformInstanceReport';

const API = 'http://localhost:8080';
const HEALTH = `${API}/platform/institutes/:instituteId/health`;
const OVERVIEW = `${API}/platform/overview`;

const failure = (status, code) => HttpResponse.json(errorBody(code), { status });

export const platformInstanceHealthHandler = (response = platformInstanceHealth()) =>
  withContract(http.get(HEALTH, () => HttpResponse.json(response)), { apiBase: API });

export const platformInstanceHealthNotFoundHandler = http.get(HEALTH, () => failure(404, 'INSTITUTE_NOT_FOUND'));

export const platformInstanceHealthForbiddenHandler = http.get(HEALTH, () => failure(403, 'FORBIDDEN'));

export const platformInstanceHealthFailingHandler = http.get(HEALTH, () => failure(500, 'INTERNAL_ERROR'));

export const platformOverviewHandler = (response = platformOverview()) =>
  withContract(http.get(OVERVIEW, () => HttpResponse.json(response)), { apiBase: API });

export const platformOverviewFailingHandler = http.get(OVERVIEW, () => failure(500, 'INTERNAL_ERROR'));

const METRICS = `${API}/platform/institutes/:instituteId/metrics`;
const ROUTES = `${API}/platform/institutes/:instituteId/routes`;

const metricParamsOf = (request) => {
  const params = new URL(request.url).searchParams;
  return {
    metric: params.get('metric') ?? 'requests',
    from: params.get('from') ?? '2026-12-20T16:00:00',
    to: params.get('to') ?? '2026-12-20T17:00:00',
    step: Number(params.get('step')) || 300,
  };
};

export const platformInstanceMetricsHandler = (seriesOf = (params) => platformInstanceMetricSeries(params)) =>
  withContract(http.get(METRICS, ({ request }) => HttpResponse.json(seriesOf(metricParamsOf(request)))), { apiBase: API });

export const platformInstanceMetricsFailingHandler = http.get(METRICS, () => failure(500, 'INTERNAL_ERROR'));

export const platformInstanceRoutesHandler = (response = platformInstanceRoutes()) =>
  withContract(http.get(ROUTES, () => HttpResponse.json(response)), { apiBase: API });

export const platformInstanceRoutesFailingHandler = http.get(ROUTES, () => failure(500, 'INTERNAL_ERROR'));

export const platformInstanceReportHandlers = [
  platformInstanceHealthHandler(),
  platformOverviewHandler(),
  platformInstanceMetricsHandler(),
  platformInstanceRoutesHandler(),
];
