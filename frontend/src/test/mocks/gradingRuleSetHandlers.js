import { http, HttpResponse } from 'msw';
import { withContract } from '@/test/contract/withContract';
import { gradingRuleSetDetailFixture, gradingRuleSetSummaryFixtures, gradingRuleSetVersionFixture, accreditationRulesFixture } from '@/test/fixtures/gradingRuleSets';

const API = 'http://localhost:8080';

async function readBody(request) {
  return request.json().catch(() => ({}));
}

function draftDetailFixture(id, name, overrides = {}) {
  return gradingRuleSetDetailFixture({
    id,
    name,
    status: 'DRAFT',
    revision: 1,
    publishedVersion: null,
    draftVersion: gradingRuleSetVersionFixture(1, accreditationRulesFixture(), 'DRAFT'),
    ...overrides,
  });
}

export const gradingRuleSetHandlers = [
  withContract(
    http.get(`${API}/grading-rule-sets`, () => HttpResponse.json(gradingRuleSetSummaryFixtures())),
    { apiBase: API },
  ),
  withContract(
    http.get(`${API}/grading-rule-sets/:id`, ({ params }) => HttpResponse.json(gradingRuleSetDetailFixture({ id: Number(params.id) }))),
    { apiBase: API },
  ),
  withContract(
    http.post(`${API}/grading-rule-sets`, async ({ request }) => {
      const body = await readBody(request);
      return HttpResponse.json(draftDetailFixture(10, body.name ?? 'Copia de la plantilla por defecto'), { status: 201 });
    }),
    { apiBase: API },
  ),
  withContract(
    http.post(`${API}/grading-rule-sets/:id/copy`, ({ params }) =>
      HttpResponse.json(draftDetailFixture(Number(params.id) + 100, 'Copia de Materias con final y 2 parciales'), { status: 201 }),
    ),
    { apiBase: API },
  ),
  withContract(
    http.put(`${API}/grading-rule-sets/:id/draft`, async ({ params, request }) => {
      const body = await readBody(request);
      const rules = body.rules ?? [];
      return HttpResponse.json(
        draftDetailFixture(Number(params.id), body.name ?? '', {
          revision: (body.revision ?? 0) + 1,
          draftVersion: gradingRuleSetVersionFixture(4, rules.map((rule, position) => ({ ...rule, otherwise: position === rules.length - 1, position: position + 1 })), 'DRAFT'),
        }),
      );
    }),
    { apiBase: API },
  ),
  withContract(
    http.post(`${API}/grading-rule-sets/:id/publish`, ({ params }) =>
      HttpResponse.json(
        gradingRuleSetDetailFixture({
          id: Number(params.id),
          revision: 8,
          publishedVersion: gradingRuleSetVersionFixture(4, accreditationRulesFixture()),
          draftVersion: null,
        }),
      ),
    ),
    { apiBase: API },
  ),
  withContract(
    http.post(`${API}/grading-rule-sets/:id/retire`, ({ params }) =>
      HttpResponse.json(gradingRuleSetDetailFixture({ id: Number(params.id), status: 'RETIRED' })),
    ),
    { apiBase: API },
  ),
];
