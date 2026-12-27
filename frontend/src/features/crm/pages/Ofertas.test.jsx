import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { contractList } from '@/test/fixtures/fromContract';
import { Ofertas } from '@/features/crm/pages/Ofertas';

vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));
vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { id: 7, nombre: 'Laura', apellido: 'Benítez' } }),
}));

const API = 'http://localhost:8080';

const money = (amount) => ({ amount, currency: 'ARS' });

const pendingOffer = {
  id: 1,
  studentId: 31,
  studentName: 'Lucía Fernández',
  category: 'SCHOLARSHIP_INSTALLMENTS',
  discountDefinitionId: 11,
  discountName: 'Beca 40 %',
  programId: 3,
  courseId: null,
  coveredInstallments: 12,
  termsPercent: 40,
  termsAmount: null,
  estimatedCost: money('384000.00'),
  overBudget: false,
  categoryBalance: money('1240000.00'),
  status: 'REQUESTED',
  reservedAsException: false,
  decisionReason: null,
  requestedByPersonId: 9,
  requestedByName: 'Marcos Ibáñez',
  requestedAt: '2026-12-19T10:00:00',
  decidedByPersonId: null,
  decidedByName: null,
  decidedAt: null,
  expiresAt: null,
  grantFailureMessage: null,
  version: 4,
};

const overBudgetOffer = { ...pendingOffer, id: 2, studentName: 'Tomás Giménez', overBudget: true, estimatedCost: money('108000.00'), categoryBalance: money('85000.00') };
const failedOffer = { ...pendingOffer, id: 3, studentName: 'Diego Cabrera', status: 'GRANT_FAILED', grantFailureMessage: 'Ya tiene una beca vigente.' };

const facets = {
  total: 3,
  status: [
    { value: 'REQUESTED', count: 2 },
    { value: 'GRANT_FAILED', count: 1 },
  ],
  category: [{ value: 'SCHOLARSHIP_INSTALLMENTS', count: 3 }],
  overBudget: [],
  requestedBy: [{ personId: 9, name: 'Marcos Ibáñez', count: 3 }],
};

function page(items) {
  return { items, page: 0, size: 10, totalElements: items.length };
}

function permissionsFor(codes) {
  return http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: codes }));
}

const DIRECTOR = ['crm.read_budget', 'crm.approve_discount_offer', 'crm.approve_budget_exception'];
const ADMIN = ['crm.read_budget', 'crm.request_discount_offer'];

function useHappyPath({ codes = DIRECTOR, offers = [pendingOffer, overBudgetOffer], detail = pendingOffer } = {}) {
  server.use(
    permissionsFor(codes),
    http.get(`${API}/programs`, () => HttpResponse.json([{ id: 3, name: 'Tecnicatura en Administración' }])),
    http.get(`${API}/courses`, () => HttpResponse.json([{ id: 5, name: 'Curso de Excel avanzado' }])),
    http.get(`${API}/discount-offers`, () => HttpResponse.json(page(offers))),
    http.get(`${API}/discount-offers/facets`, () => HttpResponse.json(facets)),
    http.get(`${API}/discount-offers/:id`, () => HttpResponse.json(detail)),
  );
}

function renderPage(route = '/director/crm/ofertas') {
  return renderWithProviders(<Ofertas />, { route });
}

async function enabledButton(name) {
  const sheet = await screen.findByRole('dialog');
  await waitFor(() => expect(within(sheet).getByRole('button', { name })).toBeEnabled());
  return within(sheet).getByRole('button', { name });
}

describe('Ofertas', () => {
  it('listsPendingOffersWithStudentTargetCostAndRequester', async () => {
    useHappyPath();
    renderPage();

    const table = await screen.findByRole('table');
    expect(await within(table).findByText('Lucía Fernández')).toBeInTheDocument();
    expect(within(table).getAllByText('Tecnicatura en Administración')).toHaveLength(2);
    expect(within(table).getAllByText('Beca 40 %')).toHaveLength(2);
    expect(within(table).getAllByText('Marcos Ibáñez')).toHaveLength(2);
    expect(within(table).getByText('Fuera del tope')).toBeInTheDocument();
  });

  it('asksTheServerForPendingOffersNewestFirstByDefault', async () => {
    const seen = [];
    useHappyPath();
    server.use(
      http.get(`${API}/discount-offers`, ({ request }) => {
        seen.push(new URL(request.url).searchParams);
        return HttpResponse.json(page([pendingOffer]));
      }),
    );
    renderPage();
    await screen.findByText('Lucía Fernández');

    expect(seen[0].getAll('statuses')).toEqual(['REQUESTED']);
    expect(seen[0].get('sort')).toBe('requestedAt,desc');
  });

  it('showsSegmentCountsFromTheFacets', async () => {
    useHappyPath();
    renderPage();

    const group = await screen.findByRole('group', { name: 'Estado de la oferta' });
    await waitFor(() => expect(within(group).getByRole('button', { name: /Pendientes/ })).toHaveTextContent('2'));
    expect(within(group).getByRole('button', { name: /Todas/ })).toHaveTextContent('3');
  });

it('warnsAboutFailedGrantsAndJumpsToThem', async () => {
  const seen = [];
  useHappyPath();
  server.use(
    http.get(`${API}/discount-offers`, ({ request }) => {
      seen.push(new URL(request.url).searchParams);
      return HttpResponse.json(page([failedOffer]));
    }),
  );
  renderPage();

  expect(await screen.findByText(/1 oferta no pudo otorgarse/)).toBeInTheDocument();
  await userEvent.click(screen.getByRole('button', { name: 'Ver otorgamientos fallidos' }));

  await waitFor(() => expect(seen.at(-1).getAll('statuses')).toEqual(['GRANT_FAILED']));
});

  it('showsTheEmptyStateWhenThereAreNoOffers', async () => {
    useHappyPath({ offers: [] });
    server.use(http.get(`${API}/discount-offers/facets`, () => HttpResponse.json({ ...facets, total: 0, status: [] })));
    renderPage('/director/crm/ofertas?estado=all');

    expect(await screen.findByText('Todavía no hay ofertas')).toBeInTheDocument();
  });

  it('showsTheLoadErrorWhenTheListFails', async () => {
    useHappyPath();
    server.use(http.get(`${API}/discount-offers`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderPage();

    expect(await screen.findByText('No pudimos cargar las ofertas')).toBeInTheDocument();
  });

  it('showsTheNoAccessStateWhenTheListAnswers403', async () => {
    useHappyPath();
    server.use(http.get(`${API}/discount-offers`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderPage();

    expect(await screen.findByText(/No tenés acceso/)).toBeInTheDocument();
  });

  it('opensTheDetailSheetFromTheDeepLink', async () => {
    useHappyPath();
    renderPage('/director/crm/ofertas?oferta=1');

    const sheet = await screen.findByRole('dialog');
    expect(await within(sheet).findByText('Recorrido')).toBeInTheDocument();
    expect(within(sheet).getByText('Pidió Marcos Ibáñez')).toBeInTheDocument();
    expect(within(sheet).getByRole('button', { name: 'Aprobar' })).toBeEnabled();
  });

  it('approvesAnOfferSendingTheVersionItSaw', async () => {
    const bodies = [];
    useHappyPath();
    server.use(
      http.post(`${API}/discount-offers/:id/approve`, async ({ request }) => {
        bodies.push(await request.json());
        return HttpResponse.json({ ...pendingOffer, status: 'APPROVED' });
      }),
    );
    renderPage('/director/crm/ofertas?oferta=1');

    await userEvent.click(await enabledButton('Aprobar'));
    const dialog = await screen.findByRole('alertdialog');
    await userEvent.click(await within(dialog).findByRole('button', { name: 'Aprobar' }));

    await waitFor(() => expect(bodies).toEqual([{ version: 4, reason: null }]));
  });

  it('requiresAReasonToRejectAnOffer', async () => {
    const bodies = [];
    useHappyPath();
    server.use(
      http.post(`${API}/discount-offers/:id/reject`, async ({ request }) => {
        bodies.push(await request.json());
        return HttpResponse.json({ ...pendingOffer, status: 'REJECTED' });
      }),
    );
    renderPage('/director/crm/ofertas?oferta=1');

    await userEvent.click(await enabledButton('Rechazar'));
    const dialog = await screen.findByRole('alertdialog');
    await userEvent.click(await within(dialog).findByRole('button', { name: 'Rechazar' }));
    expect(await within(dialog).findByText('Escribí el motivo del rechazo.')).toBeInTheDocument();
    expect(bodies).toEqual([]);

    await userEvent.type(within(dialog).getByLabelText('Motivo'), 'Pidió una beca mayor');
    await userEvent.click(await within(dialog).findByRole('button', { name: 'Rechazar' }));

    await waitFor(() => expect(bodies).toEqual([{ version: 4, reason: 'Pidió una beca mayor' }]));
  });

  it('offersTheExceptionRouteForAnOverBudgetOffer', async () => {
    useHappyPath({ detail: overBudgetOffer });
    renderPage('/director/crm/ofertas?oferta=2');

    expect(await screen.findByRole('button', { name: 'Aprobar como excepción' })).toBeEnabled();
    expect(screen.queryByRole('button', { name: 'Aprobar' })).not.toBeInTheDocument();
  });

  it('explainsAConcurrentDecisionAndOffersToReload', async () => {
    useHappyPath();
    server.use(
      http.post(`${API}/discount-offers/:id/approve`, () => HttpResponse.json(errorBody('DISCOUNT_OFFER_STALE'), { status: 409 })),
    );
    renderPage('/director/crm/ofertas?oferta=1');

    await userEvent.click(await enabledButton('Aprobar'));
    const dialog = await screen.findByRole('alertdialog');
    await userEvent.click(await within(dialog).findByRole('button', { name: 'Aprobar' }));

    expect(await within(dialog).findByText('La oferta cambió.')).toBeInTheDocument();
    expect(within(dialog).getByRole('button', { name: 'Actualizar lista' })).toBeInTheDocument();
  });

  it('locksApprovalForAnAdministrativeRole', async () => {
    useHappyPath({ codes: ADMIN });
    renderPage('/administrativo/crm/ofertas?oferta=1');

    const sheet = await screen.findByRole('dialog');
    expect(await within(sheet).findByText('Solo Dirección aprueba o rechaza.')).toBeInTheDocument();
    expect(within(sheet).getByRole('button', { name: 'Aprobar' })).toBeDisabled();
  });

  it('blocksApprovingAnOfferTheViewerRequested', async () => {
    useHappyPath({ detail: { ...pendingOffer, requestedByPersonId: 7 } });
    renderPage('/director/crm/ofertas?oferta=1');

    expect(await screen.findByText('No podés decidir una oferta que pediste vos.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Aprobar' })).not.toBeInTheDocument();
  });

  it('hidesTheRequestButtonWithoutThePermission', async () => {
    useHappyPath();
    renderPage();
    await screen.findByText('Lucía Fernández');

    expect(screen.queryByRole('button', { name: 'Pedir oferta' })).not.toBeInTheDocument();
  });

  it('requestsAnOfferThroughTheTwoStepDialog', async () => {
    const bodies = [];
    useHappyPath({ codes: ADMIN });
    server.use(
      http.get(`${API}/prospects`, () => HttpResponse.json(contractList('/prospects', [{ id: 31, nombre: 'Lucía', apellido: 'Fernández' }]))),
      http.get(`${API}/discount-offers/catalog`, () =>
        HttpResponse.json([
          { discountDefinitionId: 11, name: 'Beca 40 %', termsPercent: 40, termsAmount: null, programId: null, courseId: null, kind: 'SCHOLARSHIP' },
          { discountDefinitionId: 21, name: 'Descuento individual 15 %', termsPercent: 15, termsAmount: null, programId: null, courseId: null, kind: 'INDIVIDUAL' },
        ]),
      ),
      http.post(`${API}/discount-offers/estimate`, () =>
        HttpResponse.json({ estimatedCost: money('384000.00'), budgetAvailable: true, categoryBalance: money('1240000.00'), overBudget: false }),
      ),
      http.post(`${API}/discount-offers`, async ({ request }) => {
        bodies.push(await request.json());
        return HttpResponse.json(pendingOffer, { status: 201 });
      }),
    );
    renderPage('/administrativo/crm/ofertas');

    await userEvent.click(await screen.findByRole('button', { name: 'Pedir oferta' }));
    const dialog = await screen.findByRole('dialog', { name: 'Pedir oferta' });
    await userEvent.click(within(dialog).getByRole('combobox', { name: /Interesado/ }));
    await userEvent.click(await screen.findByText('Fernández, Lucía'));
    await userEvent.click(within(dialog).getByRole('radio', { name: /Beca/ }));
    await userEvent.selectOptions(within(dialog).getByLabelText('Carrera o curso'), 'program:3');
    await userEvent.selectOptions(within(dialog).getByLabelText('Descuento'), '11');
    expect(await within(dialog).findByText('Costo estimado')).toBeInTheDocument();
    await userEvent.click(within(dialog).getByRole('button', { name: 'Revisar cambios' }));
    await userEvent.click(within(dialog).getByRole('button', { name: 'Confirmar pedido' }));

    await waitFor(() =>
      expect(bodies).toEqual([{ studentId: 31, category: 'SCHOLARSHIP_INSTALLMENTS', discountDefinitionId: 11, programId: 3 }]),
    );
  });
});
