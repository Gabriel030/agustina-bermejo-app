import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { campaignFixture, campaignPageFixture, discountDefinitionFixture, programCohortFixture, programFixture } from '@/test/fixtures/campaigns';
import { Campaigns } from '@/features/crm/pages/Campaigns';
import { writeTabRole } from '@/lib/activeRole';

beforeEach(() => writeTabRole('DIRECTOR'));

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

function renderPage(route = '/crm/campanias') {
  return renderWithProviders(
    <Routes>
      <Route path="/crm/campanias" element={<Campaigns />} />
      <Route path="/crm/campanias/:campaignId" element={<p>Detalle abierto</p>} />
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
        const params = new URL(request.url).searchParams;
        if (params.get('size') === '25') statusesSeen.push(params.getAll('statuses'));
        return HttpResponse.json(campaignPageFixture([promotion]));
      }),
    );
    renderPage('/crm/campanias?estado=ACTIVE');

    await screen.findByText('Promo Diseño Gráfico Agosto 2027');
    await waitFor(() => expect(statusesSeen.at(-1)).toEqual(['ACTIVE']));
  });

  it('shows the new campaign action to the user who can manage campaigns', async () => {
    useCatalog();
    renderPage();

    expect(await screen.findByRole('button', { name: 'Nueva campaña' })).toBeInTheDocument();
  });

  it('shows the new campaign action locked for the read-only role', async () => {
    useCatalog({ codes: READ_ONLY });
    renderPage();

    const locked = await screen.findByRole('button', { name: 'Nueva campaña' });
    expect(locked).toHaveAttribute('aria-disabled', 'true');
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

    expect(await screen.findByText(/No pudimos cargar las campañas/)).toBeInTheDocument();
  });

it('shows how many campaigns each status has in its segment', async () => {
  useCatalog();
  server.use(
    http.get(`${API}/campaigns`, ({ request }) => {
      const statuses = new URL(request.url).searchParams.getAll('statuses');
      const totals = { '': 3, DRAFT: 1, ACTIVE: 2, ENDED: 0 };
      return HttpResponse.json({ ...campaignPageFixture([promotion]), totalElements: totals[statuses.join(',')] });
    }),
  );
  renderPage();

  const vigentes = await screen.findByRole('button', { name: /Vigentes/ });
  await waitFor(() => expect(within(vigentes).getByText('2')).toBeInTheDocument());
  expect(within(screen.getByRole('button', { name: /Todas/ })).getByText('3')).toBeInTheDocument();
});

it('narrows the loaded campaigns by name or career as the user types', async () => {
  const user = userEvent.setup();
  useCatalog();
  renderPage();

  await screen.findByText('Promo Enfermería Marzo 2027');
  await user.type(screen.getByRole('searchbox', { name: 'Buscar por campaña o carrera' }), 'diseño');

  expect(screen.getByText('Promo Diseño Gráfico Agosto 2027')).toBeInTheDocument();
  await waitFor(() => expect(screen.queryByText('Promo Enfermería Marzo 2027')).not.toBeInTheDocument(), { timeout: 3000 });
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
