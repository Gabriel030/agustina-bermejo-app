import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { errorBody } from '@/test/fixtures/errors';
import { gradingRuleSetDraftDetailFixture } from '@/test/fixtures/gradingRuleSets';
import { API, BASE_PATH, MANAGER_PERMISSION_CODES, READER_PERMISSION_CODES, mockPermissionCodes, renderGradingRuleSetScreens } from '@/test/gradingRuleSetScreens';

vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: { success: vi.fn(), error: vi.fn(), info: vi.fn() } }));

describe('GradingRuleSetNewPage', () => {
  it('given a director, when the new set opens, then a draft is created from the system template and the editor opens', async () => {
    mockPermissionCodes(MANAGER_PERMISSION_CODES);
    const requests = [];
    server.use(
      http.post(`${API}/grading-rule-sets`, async ({ request }) => {
        requests.push(await request.json());
        return HttpResponse.json(gradingRuleSetDraftDetailFixture({ id: 10, name: 'Copia de la plantilla por defecto' }), { status: 201 });
      }),
    );
    renderGradingRuleSetScreens(`${BASE_PATH}/nuevo`);

    expect(await screen.findByRole('heading', { name: 'Copia de la plantilla por defecto', level: 1 })).toBeInTheDocument();
    expect(requests).toEqual([{ name: 'Copia de la plantilla por defecto', fromSystemDefault: true }]);
  });

  it('given the creation fails, when the user retries, then the draft is created on the second attempt', async () => {
    mockPermissionCodes(MANAGER_PERMISSION_CODES);
    const user = userEvent.setup();
    let attempts = 0;
    server.use(
      http.post(`${API}/grading-rule-sets`, () => {
        attempts += 1;
        if (attempts === 1) return HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 });
        return HttpResponse.json(gradingRuleSetDraftDetailFixture({ id: 10, name: 'Copia de la plantilla por defecto' }), { status: 201 });
      }),
    );
    renderGradingRuleSetScreens(`${BASE_PATH}/nuevo`);

    await user.click(await screen.findByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByRole('heading', { name: 'Copia de la plantilla por defecto', level: 1 })).toBeInTheDocument();
    await waitFor(() => expect(attempts).toBe(2));
  });

  it('given a user without manage permission, when the new set opens, then no draft is created and the user is told why', async () => {
    mockPermissionCodes(READER_PERMISSION_CODES);
    let created = 0;
    server.use(
      http.post(`${API}/grading-rule-sets`, () => {
        created += 1;
        return HttpResponse.json(gradingRuleSetDraftDetailFixture({ id: 10 }), { status: 201 });
      }),
    );
    renderGradingRuleSetScreens(`${BASE_PATH}/nuevo`);

    expect(await screen.findByText('No tenés permiso para editar reglas')).toBeInTheDocument();
    expect(created).toBe(0);
  });
});
