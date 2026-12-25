import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { campaignFixture, campaignPageFixture, discountDefinitionFixture, programCohortFixture, programFixture } from '@/test/fixtures/campaigns';
import { Campaigns } from '@/features/crm/pages/Campaigns';

vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));

const API = 'http://localhost:8080';
const READ_ONLY = ['crm.read_campaign'];
const MANAGER = ['crm.read_campaign', 'crm.manage_campaign'];

function permissionsFor(codes) {
  return http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: codes }));
}

const promotion = campaignFixture({ id: 1, name: 'Promo Diseño Gráfico Agosto 2027', status: 'ACTIVE' });
const draft = campaignFixture({
  id: 2,
  name: 'Promo Enfermería Marzo 2027',
  discountDefinitionId: 12,
  programId: 4,
  programCohortId: 22,
  status: 'DRAFT',
  validFrom: '2027-03-01',
  validTo: '2027-03-31',
});

function useCatalog({ campaigns = [promotion, draft], codes = MANAGER } = {}) {
  server.use(
    permissionsFor(codes),
    http.get(`${API}/campaigns`, () => HttpResponse.json(campaignPageFixture(campaigns))),
    http.get(`${API}/discount-definitions`, () =>
      HttpResponse.json([
        discountDefinitionFixture({ id: 11, name: 'Promo Diseño Gráfico 15 %' }),
        discountDefinitionFixture({ id: 12, name: 'Promo Enfermería 10 %', programId: 4 }),
      ]),
    ),
    http.get(`${API}/programs`, () =>
      HttpResponse.json([programFixture({ id: 3, name: 'Tecnicatura en Diseño Gráfico' }), programFixture({ id: 4, name: 'Enfermería Universitaria' })]),
    ),
    http.get(`${API}/programs/:programId/cohorts`, ({ params }) =>
      HttpResponse.json(
        params.programId === '3'
          ? [programCohortFixture({ id: 21, programId: 3, label: 'Agosto 2027' })]
          : [programCohortFixture({ id: 22, programId: 4, label: 'Marzo 2027' })],
      ),
    ),
  );
}

function renderPage(route = '/director/crm/campanias') {
  return renderWithProviders(
    <Routes>
      <Route path="/director/crm/campanias" element={<Campaigns />} />
      <Route path="/director/crm/campanias/:campaignId" element={<p>Detalle abierto</p>} />
    </Routes>,
    { route },
  );
}

describe('Campaigns list', () => {
  it('lists each campaign with its definition, career, cohort, validity and status', async () => {
    useCatalog();
    renderPage();

    await screen.findByText('Promo Diseño Gráfico Agosto 2027');
    const table = screen.getByRole('table');
    expect(within(table).getByText('Promo Diseño Gráfico 15 %')).toBeInTheDocument();
    expect(within(table).getByText('Tecnicatura en Diseño Gráfico')).toBeInTheDocument();
    expect(within(table).getByText('Agosto 2027')).toBeInTheDocument();
    expect(within(table).getByText('Vigente')).toBeInTheDocument();
    expect(within(table).getByText('Borrador')).toBeInTheDocument();
  });

it('shows that a whole-career campaign applies to every cohort', async () => {
  useCatalog({ campaigns: [campaignFixture({ id: 3, name: 'Promo toda la carrera', programCohortId: null, status: 'ACTIVE' })] });
  renderPage();

  await screen.findByText('Promo toda la carrera');
  expect(screen.getByText('Todas las cohortes')).toBeInTheDocument();
});

  it('asks the server for the status of the segment chosen in the URL', async () => {
    const statusesSeen = [];
    useCatalog();
    server.use(
      http.get(`${API}/campaigns`, ({ request }) => {
        statusesSeen.push(new URL(request.url).searchParams.getAll('statuses'));
        return HttpResponse.json(campaignPageFixture([promotion]));
      }),
    );
    renderPage('/director/crm/campanias?estado=ACTIVE');

    await screen.findByText('Promo Diseño Gráfico Agosto 2027');
    await waitFor(() => expect(statusesSeen.at(-1)).toEqual(['ACTIVE']));
  });

  it('shows the new campaign action to the user who can manage campaigns', async () => {
    useCatalog();
    renderPage();

    expect(await screen.findByRole('button', { name: 'Nueva campaña' })).toBeInTheDocument();
  });

  it('hides the new campaign action and explains the read-only role', async () => {
    useCatalog({ codes: READ_ONLY });
    renderPage();

    expect(await screen.findByText('Tu rol puede ver las campañas, pero las gestiona Dirección.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Nueva campaña' })).not.toBeInTheDocument();
  });

  it('explains that the user has no access when the campaigns permission is missing', async () => {
    useCatalog({ codes: ['crm.read_budget'] });
    renderPage();

    expect(await screen.findByText('No tenés acceso a las campañas')).toBeInTheDocument();
  });

  it('invites the first campaign when the school has none', async () => {
    useCatalog({ campaigns: [] });
    renderPage();

    expect(await screen.findByText('Todavía no hay campañas')).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: 'Nueva campaña' }).length).toBeGreaterThan(0);
  });

  it('offers a retry when the campaigns cannot be loaded', async () => {
    useCatalog();
    server.use(
      http.get(`${API}/campaigns`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })),
    );
    renderPage();

    expect(await screen.findByText('No pudimos cargar las campañas')).toBeInTheDocument();
  });

  it('opens the detail of a campaign when its row is clicked', async () => {
    const user = userEvent.setup();
    useCatalog();
    renderPage();

    await screen.findByText('Promo Diseño Gráfico Agosto 2027');
    await user.click(screen.getByRole('row', { name: /Promo Diseño Gráfico Agosto 2027/ }));

    expect(await screen.findByText('Detalle abierto')).toBeInTheDocument();
  });
});
