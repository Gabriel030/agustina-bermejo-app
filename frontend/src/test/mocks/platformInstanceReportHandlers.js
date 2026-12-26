import { http, HttpResponse } from 'msw';
import { withContract } from '@/test/contract/withContract';
import { errorBody } from '@/test/fixtures/errors';
import { platformInstanceLastReport } from '@/test/fixtures/platformInstanceReport';

const API = 'http://localhost:8080';
const LAST_REPORT = `${API}/platform/institutes/:instituteId/last-report`;

const failure = (status, code) => HttpResponse.json(errorBody(code), { status });

export const platformInstanceLastReportHandler = (response = platformInstanceLastReport()) =>
  withContract(http.get(LAST_REPORT, () => HttpResponse.json(response)), { apiBase: API });

export const platformInstanceLastReportNotFoundHandler = http.get(LAST_REPORT, () => failure(404, 'INSTITUTE_NOT_FOUND'));

export const platformInstanceLastReportForbiddenHandler = http.get(LAST_REPORT, () => failure(403, 'FORBIDDEN'));

export const platformInstanceLastReportFailingHandler = http.get(LAST_REPORT, () => failure(500, 'INTERNAL_ERROR'));

export const platformInstanceReportHandlers = [platformInstanceLastReportHandler()];
