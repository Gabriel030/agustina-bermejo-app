import { describe, expect, it, vi, beforeEach } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { errorBody } from '@/test/fixtures/errors';
import { gradingRuleSetDetailFixture, gradingRuleSetSummaryFixtures } from '@/test/fixtures/gradingRuleSets';
import { API, BASE_PATH, MANAGER_PERMISSION_CODES, READER_PERMISSION_CODES, mockPermissionCodes, renderGradingRuleSetScreens } from '@/test/gradingRuleSetScreens';

const toastMock = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn(), info: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: toastMock }));

const CUSTOM_SET_NAME = 'Materias con final y 2 parciales';
const DRAFT_SET_NAME = 'Talleres sin final';

function captureRequests(method, path, { status, responseBody }) {
  const captured = { calls: 0, body: null };
  server.use(
    http.all(`${API}${path}`, async ({ request }) => {
      if (request.method !== method) return undefined;
      captured.calls += 1;
      captured.body = await request.json().catch(() => null);
      return HttpResponse.json(responseBody, { status });
    }),
  );
  return captured;
}

describe('GradingRuleSetListPage', () => {
  beforeEach(() => {
    toastMock.success.mockClear();
    toastMock.error.mockClear();
  });

  it('given a director with manage permission, when the list loads, then shows every set with its status and version', async () => {
    mockPermissionCodes(MANAGER_PERMISSION_CODES);
    renderGradingRuleSetScreens();

    expect(await screen.findByText(CUSTOM_SET_NAME, {}, { timeout: 3000 })).toBeInTheDocument();
    expect(screen.getAllByText('Del sistema').length).toBeGreaterThan(0);
    expect(screen.getAllByText('Borrador').length).toBeGreaterThan(0);
    expect(screen.getAllByText('Dado de baja').length).toBeGreaterThan(0);
    expect(screen.getAllByText('Plantilla por defecto del sistema').length).toBeGreaterThan(0);
  });

  it('given a director, when the list loads, then the custom set can be edited from its row', async () => {
    mockPermissionCodes(MANAGER_PERMISSION_CODES);
    const user = userEvent.setup();
    renderGradingRuleSetScreens();

    const [editButton] = await screen.findAllByRole('button', { name: `Editar ${CUSTOM_SET_NAME}` });
    await user.click(editButton);

    expect(await screen.findByRole('heading', { name: CUSTOM_SET_NAME, level: 1 })).toBeInTheDocument();
  });

  it('given a user without manage permission, when the list loads, then the new set button is disabled and no row action is offered', async () => {
    mockPermissionCodes(READER_PERMISSION_CODES);
    renderGradingRuleSetScreens();

    await screen.findAllByText(CUSTOM_SET_NAME);
    expect(screen.getByRole('button', { name: 'Nuevo conjunto' })).toBeDisabled();
    expect(screen.queryByRole('button', { name: `Editar ${CUSTOM_SET_NAME}` })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: `Copiar Plantilla por defecto del sistema` })).not.toBeInTheDocument();
  });

  it('given only the system template, when the list loads, then shows the empty state about own sets', async () => {
    mockPermissionCodes(MANAGER_PERMISSION_CODES);
    server.use(http.get(`${API}/grading-rule-sets`, () => HttpResponse.json([gradingRuleSetSummaryFixtures()[0]])));
    renderGradingRuleSetScreens();

    expect(await screen.findByText('Todavía no armaste conjuntos propios')).toBeInTheDocument();
    expect(screen.getByText('Hoy todas las materias usan la plantilla del sistema. Copiala para adaptarla o armá uno desde cero.')).toBeInTheDocument();
  });

  it('given the list fails once, when the user retries, then the sets are shown', async () => {
    mockPermissionCodes(MANAGER_PERMISSION_CODES);
    const user = userEvent.setup();
    let attempts = 0;
    server.use(
      http.get(`${API}/grading-rule-sets`, () => {
        attempts += 1;
        if (attempts === 1) return HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 });
        return HttpResponse.json(gradingRuleSetSummaryFixtures());
      }),
    );
    renderGradingRuleSetScreens();

    await user.click(await screen.findByRole('button', { name: 'Reintentar' }));

    expect((await screen.findAllByText(CUSTOM_SET_NAME)).length).toBeGreaterThan(0);
  });

  it('given a user without read permission, when the list loads, then shows the locked screen message', async () => {
    mockPermissionCodes([]);
    server.use(http.get(`${API}/grading-rule-sets`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderGradingRuleSetScreens();

    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
    expect(screen.getByText('Las reglas de aprobación las administran el Director y el Subdirector.')).toBeInTheDocument();
  });

  it('given the system template row, when the user copies it, then a new draft is created from the template', async () => {
    mockPermissionCodes(MANAGER_PERMISSION_CODES);
    const user = userEvent.setup();
    const created = captureRequests('POST', '/grading-rule-sets', { status: 201, responseBody: gradingRuleSetDetailFixture({ id: 10, name: 'Copia de la plantilla por defecto', status: 'DRAFT', publishedVersion: null }) });
    renderGradingRuleSetScreens();

    await user.click(await screen.findByRole('button', { name: 'Copiar Plantilla por defecto del sistema' }));

    await waitFor(() => expect(created.calls).toBe(1));
    expect(created.body).toEqual({ name: 'Copia de la plantilla por defecto', fromSystemDefault: true });
  });

  it('given a custom set row, when the user copies it from the menu, then the copy opens in the editor', async () => {
    mockPermissionCodes(MANAGER_PERMISSION_CODES);
    const user = userEvent.setup();
    renderGradingRuleSetScreens();

    await user.click(await screen.findByRole('button', { name: `Más acciones para ${CUSTOM_SET_NAME}` }));
    await user.click(await screen.findByRole('menuitem', { name: 'Copiar' }));

    expect(await screen.findByRole('heading', { name: `Copia de ${CUSTOM_SET_NAME}`, level: 1 })).toBeInTheDocument();
  });

  it('given a draft set row, when the user retires it and confirms, then the set is retired and the user is told', async () => {
    mockPermissionCodes(MANAGER_PERMISSION_CODES);
    const user = userEvent.setup();
    const retired = captureRequests('POST', '/grading-rule-sets/5/retire', { status: 200, responseBody: gradingRuleSetDetailFixture({ id: 5, name: DRAFT_SET_NAME, status: 'RETIRED' }) });
    renderGradingRuleSetScreens();

    await user.click(await screen.findByRole('button', { name: `Más acciones para ${DRAFT_SET_NAME}` }));
    await user.click(await screen.findByRole('menuitem', { name: 'Dar de baja…' }));
    const dialog = await screen.findByRole('alertdialog');
    expect(within(dialog).getByText(`¿Dar de baja «${DRAFT_SET_NAME}»?`)).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Dar de baja' }));

    await waitFor(() => expect(retired.calls).toBe(1));
    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith(`«${DRAFT_SET_NAME}» quedó dado de baja.`));
  });

  it('given the list, when the user taps Probar reglas, then the simulator opens', async () => {
    mockPermissionCodes(READER_PERMISSION_CODES);
    const user = userEvent.setup();
    renderGradingRuleSetScreens(BASE_PATH);

    await user.click(await screen.findByRole('button', { name: 'Probar reglas' }));

    expect(await screen.findByRole('heading', { name: 'Probar reglas de aprobación' })).toBeInTheDocument();
  });
});
