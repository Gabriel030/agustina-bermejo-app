import { http, HttpResponse } from 'msw';
import { withContract } from '@/test/contract/withContract';

const API = 'http://localhost:8080';

export const gradeRoundingSettingFixture = (overrides = {}) => ({
  effectiveFromYear: 2027,
  courseworkMode: 'NEAREST_INTEGER',
  finalMode: 'NONE',
  finalDecimals: 1,
  updatedAt: '2026-12-25T10:00:00',
  ...overrides,
});

export const gradeRoundingOverviewFixture = (overrides = {}) => ({
  inForce: {
    year: 2026,
    source: 'DEFAULT',
    effectiveFromYear: null,
    courseworkMode: 'NONE',
    finalMode: 'NONE',
    finalDecimals: 2,
  },
  settings: [],
  ...overrides,
});

const changed = async (request, effectiveFromYear) => {
  const body = await request.json().catch(() => ({}));
  return HttpResponse.json(gradeRoundingSettingFixture({ ...body, effectiveFromYear: Number(effectiveFromYear) }));
};

export const gradeRoundingHandlers = [
  withContract(http.get(`${API}/grade-rounding/institute`, () => HttpResponse.json(gradeRoundingOverviewFixture())), { apiBase: API }),
  withContract(http.put(`${API}/grade-rounding/institute/:effectiveFromYear`, ({ request, params }) => changed(request, params.effectiveFromYear)), {
    apiBase: API,
  }),
  withContract(http.get(`${API}/subjects/:subjectId/grade-rounding`, () => HttpResponse.json(gradeRoundingOverviewFixture())), { apiBase: API }),
  withContract(
    http.put(`${API}/subjects/:subjectId/grade-rounding/:effectiveFromYear`, ({ request, params }) => changed(request, params.effectiveFromYear)),
    { apiBase: API },
  ),
];
