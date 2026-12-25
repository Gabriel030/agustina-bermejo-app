import { describe, expect, it, vi, beforeEach } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { errorBody } from '@/test/fixtures/errors';
import { gradingRuleSetDetailFixture, gradingRuleSetDraftDetailFixture, gradingRuleSetVersionFixture } from '@/test/fixtures/gradingRuleSets';
import { API, BASE_PATH, MANAGER_PERMISSION_CODES, READER_PERMISSION_CODES, mockPermissionCodes, renderGradingRuleSetScreens } from '@/test/gradingRuleSetScreens';

const toastMock = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn(), info: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: toastMock }));

const ACTIVE_SET_PATH = `${BASE_PATH}/2`;
const ACTIVE_SET_NAME = 'Materias con final y 2 parciales';

function captureRequest(method, path, respond) {
  const captured = { calls: 0, body: null };
  server.use(
    http.all(`${API}${path}`, async ({ request }) => {
      if (request.method !== method) return undefined;
      captured.calls += 1;
      captured.body = await request.json().catch(() => null);
      return respond(captured.body);
    }),
  );
  return captured;
}

function ruleArticleNames() {
  return screen.getAllByRole('article').map((article) => article.getAttribute('aria-label'));
}

async function openActiveSet(user) {
  mockPermissionCodes(MANAGER_PERMISSION_CODES);
  renderGradingRuleSetScreens(ACTIVE_SET_PATH);
  await screen.findByRole('heading', { name: ACTIVE_SET_NAME, level: 1 });
  return user;
}

describe('GradingRuleSetEditorPage', () => {
  beforeEach(() => {
    toastMock.success.mockClear();
    toastMock.error.mockClear();
  });

  it('given an active set, when the editor opens, then shows the rules in order with the fixed last rule and the next cycle', async () => {
    await openActiveSet(userEvent.setup());

    expect(ruleArticleNames()).toEqual(['Regla 1', 'Regla 2', 'Regla 3', 'Regla 4, en cualquier otro caso']);
    expect(screen.getByLabelText('Nombre de la regla 2')).toHaveValue('Promociona con todos los parciales');
    expect(screen.getByText('Próximo ciclo')).toBeInTheDocument();
    expect(screen.getByText('Está activo: los cambios rigen desde el próximo ciclo. Los cierres ya confirmados no se recalculan.')).toBeInTheDocument();
  });

  it('given a rule in the middle, when the user moves it up, then it becomes the first rule', async () => {
    const user = await openActiveSet(userEvent.setup());

    await user.click(screen.getByRole('button', { name: 'Subir regla 2: Promociona con todos los parciales' }));

    expect(screen.getByLabelText('Nombre de la regla 1')).toHaveValue('Promociona con todos los parciales');
    expect(screen.getByLabelText('Nombre de la regla 2')).toHaveValue('Trabajo práctico desaprobado');
  });

  it('given the last movable rule, when the user looks at its move down control, then the control is disabled', async () => {
    await openActiveSet(userEvent.setup());

    expect(screen.getByRole('button', { name: 'Bajar regla 3: Parcial desaprobado' })).toBeDisabled();
  });

  it('given the fixed last rule, when the editor shows it, then it has no move or remove controls', async () => {
    await openActiveSet(userEvent.setup());

    const fixedRule = screen.getByRole('article', { name: 'Regla 4, en cualquier otro caso' });
    expect(within(fixedRule).queryByRole('button', { name: /Quitar|Subir|Bajar/ })).not.toBeInTheDocument();
  });

  it('given a new rule without name, outcome or threshold, when the user asks to review, then lists each problem and focuses the first one', async () => {
    const user = await openActiveSet(userEvent.setup());

    await user.click(screen.getByRole('button', { name: '+ Agregar regla' }));
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    expect(await screen.findByText('Hay 3 cosas para corregir:')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Escribí un nombre para la regla 4.' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Elegí un resultado para la regla 4.' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Falta la nota de la condición 1 de la regla 4.' })).toBeInTheDocument();
    expect(screen.getByLabelText('Nombre de la regla 4')).toHaveFocus();
  });

  it('given a valid change, when the user reviews it and publishes, then the draft is sent with its revision and the user returns to the list', async () => {
    const user = await openActiveSet(userEvent.setup());
    const saved = captureRequest('PUT', `/grading-rule-sets/2/draft`, (body) =>
      HttpResponse.json(gradingRuleSetDetailFixture({ id: 2, name: body.name, revision: body.revision + 1, status: 'ACTIVE', draftVersion: gradingRuleSetVersionFixture(4, [], 'DRAFT') })),
    );

    await user.clear(screen.getByLabelText('Nombre'));
    await user.type(screen.getByLabelText('Nombre'), 'Materias con final y 2 parciales v4');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    const dialog = await screen.findByRole('dialog');
    expect(within(dialog).getByText('Nombre del conjunto')).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Siguiente' }));
    await user.click(within(dialog).getByRole('button', { name: 'Publicar versión 4' }));

    await waitFor(() => expect(saved.calls).toBe(1));
    expect(saved.body.revision).toBe(7);
    expect(saved.body.name).toBe('Materias con final y 2 parciales v4');
    expect(await screen.findByRole('heading', { name: 'Reglas de aprobación', level: 1 })).toBeInTheDocument();
    expect(toastMock.success).toHaveBeenCalledWith('Versión 4 publicada. Rige desde el próximo ciclo.');
  });

  it('given the set was changed by someone else, when publishing, then shows the conflict and the two ways to continue', async () => {
    const user = await openActiveSet(userEvent.setup());
    captureRequest('PUT', '/grading-rule-sets/2/draft', () => HttpResponse.json(errorBody('GRADING_RULE_SET_REVISION_MISMATCH'), { status: 409 }));

    await user.clear(screen.getByLabelText('Nombre'));
    await user.type(screen.getByLabelText('Nombre'), 'Otro nombre');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await user.click(within(await screen.findByRole('dialog')).getByRole('button', { name: 'Siguiente' }));
    await user.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Publicar versión 4' }));

    expect(await screen.findByText('Otra persona cambió este conjunto mientras lo editabas.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Ver su versión' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Recargar y rehacer mis cambios' })).toBeInTheDocument();
    expect(screen.getByLabelText('Nombre')).toHaveValue('Otro nombre');
  });

  it('given a retired set, when the editor opens, then its fields are read only and the user can copy it to edit', async () => {
    const user = userEvent.setup();
    mockPermissionCodes(MANAGER_PERMISSION_CODES);
    server.use(
      http.get(`${API}/grading-rule-sets/6`, () =>
        HttpResponse.json(gradingRuleSetDetailFixture({ id: 6, name: 'Régimen 2024 con promoción al 8', status: 'RETIRED' })),
      ),
    );
    renderGradingRuleSetScreens(`${BASE_PATH}/6`);

    await screen.findByRole('heading', { name: 'Régimen 2024 con promoción al 8', level: 1 });
    expect(screen.getByLabelText('Nombre')).toBeDisabled();
    expect(screen.queryByRole('button', { name: '+ Agregar regla' })).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Copiar y editar' }));

    expect(await screen.findByRole('heading', { name: 'Copia de Materias con final y 2 parciales', level: 1 })).toBeInTheDocument();
  });

  it('given a user without manage permission, when the editor opens, then it says the user cannot edit rules', async () => {
    mockPermissionCodes(READER_PERMISSION_CODES);
    renderGradingRuleSetScreens(ACTIVE_SET_PATH);

    expect(await screen.findByText('No tenés permiso para editar reglas')).toBeInTheDocument();
    expect(screen.getByText('Pedile al Director o al Subdirector que haga el cambio.')).toBeInTheDocument();
  });

  it('given a draft with a change, when the user saves the draft, then the draft is sent with its revision and confirmed', async () => {
    const user = userEvent.setup();
    mockPermissionCodes(MANAGER_PERMISSION_CODES);
    server.use(http.get(`${API}/grading-rule-sets/5`, () => HttpResponse.json(gradingRuleSetDraftDetailFixture({ id: 5, name: 'Talleres sin final' }))));
    const saved = captureRequest('PUT', '/grading-rule-sets/5/draft', (body) =>
      HttpResponse.json(gradingRuleSetDraftDetailFixture({ id: 5, name: body.name, revision: body.revision + 1 })),
    );
    renderGradingRuleSetScreens(`${BASE_PATH}/5`);
    await screen.findByRole('heading', { name: 'Talleres sin final', level: 1 });

    await user.type(screen.getByLabelText('Nombre'), ' 2027');
    await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));

    await waitFor(() => expect(saved.calls).toBe(1));
    expect(saved.body.revision).toBe(1);
    expect(saved.body.name).toBe('Talleres sin final 2027');
    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Borrador guardado.'));
  });

  it('given unsaved changes, when the user cancels, then asks before discarding them', async () => {
    const user = await openActiveSet(userEvent.setup());

    await user.type(screen.getByLabelText('Nombre'), ' final');
    await user.click(screen.getByRole('button', { name: 'Cancelar' }));

    const dialog = await screen.findByRole('alertdialog');
    expect(within(dialog).getByText('¿Descartar los cambios?')).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Seguir editando' }));
    await waitFor(() => expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument());
    expect(screen.getByLabelText('Nombre')).toHaveValue(`${ACTIVE_SET_NAME} final`);
  });

  it('given the editor, when the user asks to test with example grades, then the simulator opens', async () => {
    const user = await openActiveSet(userEvent.setup());

    await user.click(screen.getByRole('button', { name: 'Probar con notas de ejemplo' }));

    expect(await screen.findByRole('heading', { name: 'Probar reglas de aprobación', level: 1 })).toBeInTheDocument();
  });
});
