import { afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { DirectorEsquemasEvaluacion } from './DirectorEsquemasEvaluacion';

const API = 'http://localhost:8080';

const ESQUEMAS = [
  { id: 1, name: 'Promocional', examCountExpected: 2, hasFinal: true, minRegularGrade: 4, minApprovalGrade: 6, promotionMinGrade: 8, aggregationMethod: 'SIMPLE_AVERAGE', inUse: true },
  { id: 5, name: 'Reglamento borrador', examCountExpected: 3, hasFinal: true, minRegularGrade: 4, minApprovalGrade: 6, promotionMinGrade: null, aggregationMethod: 'SIMPLE_AVERAGE', inUse: false },
];

function mockearEsquemas() {
  server.use(http.get(`${API}/evaluation-schemes`, () => HttpResponse.json(ESQUEMAS)));
}

async function openNewScheme(user) {
  await user.click(await screen.findByRole('button', { name: 'Nuevo esquema' }));
}

function mockCreateScheme(capture) {
  server.use(
    http.post(`${API}/evaluation-schemes`, async ({ request }) => {
      capture.body = await request.json();
      return HttpResponse.json({ id: 9, ...capture.body, inUse: false }, { status: 201 });
    }),
  );
}

describe('DirectorEsquemasEvaluacion', () => {
  it('createsPromotionalSchemeWithCourseworkAndRecoveryQuota', async () => {
    mockearEsquemas();
    const sent = {};
    mockCreateScheme(sent);
    const user = userEvent.setup();
    renderWithProviders(<DirectorEsquemasEvaluacion />);

    await openNewScheme(user);
    await user.type(await screen.findByLabelText('Nombre (opcional)'), 'Reglamento 2027');
    const courseworkGroup = screen.getByText('Cantidad de TPs').parentElement;
    await user.click(within(courseworkGroup).getByRole('button', { name: '2' }));
    const recovery = screen.getByLabelText('Máximo de recuperatorios por alumno');
    await user.clear(recovery);
    await user.type(recovery, '3');
    await user.click(screen.getByRole('button', { name: 'Crear esquema' }));

    await waitFor(() => expect(sent.body).toBeDefined());
    expect(sent.body).toMatchObject({
      name: 'Reglamento 2027',
      aggregationMethod: 'SIMPLE_AVERAGE',
      examCountExpected: 2,
      tpCountExpected: 2,
      hasFinal: true,
      promotionMinGrade: 7,
      recoveryQuota: 3,
    });
  });

  it('blocksSchemeWithGradesOutsideOneToTen', async () => {
    mockearEsquemas();
    const user = userEvent.setup();
    renderWithProviders(<DirectorEsquemasEvaluacion />);

    await openNewScheme(user);
    const approval = await screen.findByLabelText('Nota mínima para aprobar el final');
    await user.clear(approval);
    await user.type(approval, '15');

    expect(screen.getAllByText('Ingresá una nota del 1 al 10.').length).toBeGreaterThan(0);
    expect(screen.getByRole('button', { name: 'Crear esquema' })).toBeDisabled();
  });

  it('blocksPromotionGradeLowerThanApprovalGrade', async () => {
    mockearEsquemas();
    const user = userEvent.setup();
    renderWithProviders(<DirectorEsquemasEvaluacion />);

    await openNewScheme(user);
    const promotion = await screen.findByLabelText('Nota mínima de parcial para promocionar');
    await user.clear(promotion);
    await user.type(promotion, '3');

    expect(screen.getByText(/El mínimo para promocionar no puede ser menor/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Crear esquema' })).toBeDisabled();
  });

  it('withoutFinalHidesPromotionAndSendsNoPromotionGrade', async () => {
    mockearEsquemas();
    const sent = {};
    mockCreateScheme(sent);
    const user = userEvent.setup();
    renderWithProviders(<DirectorEsquemasEvaluacion />);

    await openNewScheme(user);
    await user.click(await screen.findByRole('button', { name: 'Sin final' }));
    expect(screen.queryByLabelText('Nota mínima de parcial para promocionar')).not.toBeInTheDocument();
    expect(screen.getByLabelText('Nota mínima de parcial para aprobar')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Crear esquema' }));

    await waitFor(() => expect(sent.body).toBeDefined());
    expect(sent.body.hasFinal).toBe(false);
    expect(sent.body.promotionMinGrade).toBeNull();
    expect(sent.body.minRegularGrade).toBe(sent.body.minApprovalGrade);
  });

  it('mandatoryFinalSendsNoPromotionGrade', async () => {
    mockearEsquemas();
    const sent = {};
    mockCreateScheme(sent);
    const user = userEvent.setup();
    renderWithProviders(<DirectorEsquemasEvaluacion />);

    await openNewScheme(user);
    await user.click(await screen.findByRole('button', { name: 'Final obligatorio' }));
    expect(screen.getByText('Con final obligatorio la materia no puede ser promocional.')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Crear esquema' }));

    await waitFor(() => expect(sent.body).toBeDefined());
    expect(sent.body.hasFinal).toBe(true);
    expect(sent.body.promotionMinGrade).toBeNull();
  });

  it('loadsAnExistingSchemeIntoTheFields', async () => {
    mockearEsquemas();
    const user = userEvent.setup();
    renderWithProviders(<DirectorEsquemasEvaluacion />);

    await openNewScheme(user);
    await user.click(await screen.findByLabelText('Partir de un esquema existente (opcional)'));
    await user.click(await screen.findByRole('option', { name: 'Promocional' }));

    expect(screen.getByLabelText('Nota mínima de parcial para promocionar')).toHaveValue(8);
  });

  it('editsAnUnusedSchemeAndSavesItWithPut', async () => {
    mockearEsquemas();
    let sent;
    server.use(
      http.put(`${API}/evaluation-schemes/5`, async ({ request }) => {
        sent = await request.json();
        return HttpResponse.json({ id: 5, ...sent, inUse: false });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorEsquemasEvaluacion />);

    await user.click(await screen.findByRole('button', { name: 'Editar Reglamento borrador' }));
    expect(screen.getByText('Editar esquema')).toBeInTheDocument();
    const name = screen.getByLabelText('Nombre (opcional)');
    await user.clear(name);
    await user.type(name, 'Reglamento 2027');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    await waitFor(() => expect(screen.queryByText('Editar esquema')).not.toBeInTheDocument());
    expect(sent.name).toBe('Reglamento 2027');
    expect(sent.examCountExpected).toBe(3);
    expect(screen.queryByRole('button', { name: 'Editar Promocional' })).not.toBeInTheDocument();
  });

  it('showsNoFormUntilNewSchemeIsPressedAndClosesItAfterSaving', async () => {
    mockearEsquemas();
    mockCreateScheme({});
    const user = userEvent.setup();
    renderWithProviders(<DirectorEsquemasEvaluacion />);

    await screen.findByText('Reglamento borrador');
    expect(screen.queryByLabelText('Nombre (opcional)')).not.toBeInTheDocument();
    await openNewScheme(user);
    expect(await screen.findByLabelText('Nombre (opcional)')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Crear esquema' }));

    await waitFor(() => expect(screen.queryByLabelText('Nombre (opcional)')).not.toBeInTheDocument());
  });

  it('duplicatesAnInUseSchemeIntoThePreloadedPanelAndCreatesANewOne', async () => {
    mockearEsquemas();
    const sent = {};
    mockCreateScheme(sent);
    const user = userEvent.setup();
    renderWithProviders(<DirectorEsquemasEvaluacion />);

    await user.click(await screen.findByRole('button', { name: 'Duplicar Promocional' }));

    expect(screen.getByRole('heading', { name: 'Nuevo esquema' })).toBeInTheDocument();
    expect(screen.getByLabelText('Nombre (opcional)')).toHaveValue('Promocional (copia)');
    expect(screen.getByLabelText('Nota mínima de parcial para promocionar')).toHaveValue(8);
    await user.click(screen.getByRole('button', { name: 'Crear esquema' }));

    await waitFor(() => expect(sent.body).toBeDefined());
    expect(sent.body.name).toBe('Promocional (copia)');
    expect(sent.body.promotionMinGrade).toBe(8);
  });

  it('listsSchemesInATableWithRangeFooterAndSearch', async () => {
    mockearEsquemas();
    const user = userEvent.setup();
    renderWithProviders(<DirectorEsquemasEvaluacion />);

    expect(await screen.findByText(/Mostrando 1–2 de 2/)).toBeInTheDocument();
    expect(screen.getByText('En uso')).toBeInTheDocument();
    expect(screen.getByText('Sin uso')).toBeInTheDocument();
    await user.type(screen.getByRole('searchbox', { name: 'Buscar esquema' }), 'borrador');

    await waitFor(() => expect(screen.queryByText('Promocional')).not.toBeInTheDocument());
    expect(screen.getByText('Reglamento borrador')).toBeInTheDocument();
  });

  it('showsThePolicyDescriptionAndMovesTheUsageNoteToATooltip', async () => {
    mockearEsquemas();
    const user = userEvent.setup();
    renderWithProviders(<DirectorEsquemasEvaluacion />);

    expect(
      await screen.findByText('Política institucional: mínimos, promoción y régimen. Se usan al definir cada materia y las comisiones los heredan.'),
    ).toBeInTheDocument();
    expect(screen.queryByText(/Un esquema «En uso» ya está asignado/)).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Cómo se usan los esquemas' }));
    expect(await screen.findByText(/Un esquema «En uso» ya está asignado/)).toBeInTheDocument();
  });
});

describe('DirectorEsquemasEvaluacion — mobile', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('showsSchemesAsCardsWithASortAndFilterSheetAndNoTable', async () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    mockearEsquemas();
    const user = userEvent.setup();
    renderWithProviders(<DirectorEsquemasEvaluacion />);

    expect(await screen.findByText('Reglamento borrador')).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Duplicar Reglamento borrador' })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Ordenar y filtrar' }));
    expect(await screen.findByRole('dialog', { name: 'Ordenar y filtrar' })).toBeInTheDocument();
  });
});

describe('DirectorEsquemasEvaluacion — load failure', () => {
  it('shows the error state and reloads the schemes on retry', async () => {
    server.use(http.get(`${API}/evaluation-schemes`, () => new HttpResponse(null, { status: 500 })));
    const user = userEvent.setup();
    renderWithProviders(<DirectorEsquemasEvaluacion />);

    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos cargar los esquemas');
    mockearEsquemas();
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Reglamento borrador')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });
});
