import { http, HttpResponse } from 'msw';
import { withContract } from '@/test/contract/withContract';
import { errorBody } from '@/test/fixtures/errors';
import { platformInstanceHealth, platformOverview } from '@/test/fixtures/platformInstanceReport';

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

export const platformInstanceReportHandlers = [platformInstanceHealthHandler(), platformOverviewHandler()];
