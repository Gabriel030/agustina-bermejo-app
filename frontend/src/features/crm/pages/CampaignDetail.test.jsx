import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { campaignFixture, discountDefinitionFixture, programCohortFixture, programFixture } from '@/test/fixtures/campaigns';
import { CampaignDetail } from '@/features/crm/pages/CampaignDetail';

vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));
const toastMock = vi.hoisted(() => ({ error: vi.fn(), success: vi.fn() }));
vi.mock('@/components/ui/toast-store', () => ({ toast: toastMock }));

const API = 'http://localhost:8080';
const MANAGER = ['crm.read_campaign', 'crm.manage_campaign'];

function permissionsFor(codes) {
  return http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: codes }));
}

function useCampaign({ campaign = campaignFixture(), codes = MANAGER, activation = null } = {}) {
  server.use(
    permissionsFor(codes),
    http.get(`${API}/campaigns/:campaignId`, () => HttpResponse.json(campaign)),
    http.get(`${API}/discount-definitions`, () =>
      HttpResponse.json([discountDefinitionFixture({ id: 11, name: 'Promo Diseño Gráfico 15 %' })]),
    ),
    http.get(`${API}/programs`, () => HttpResponse.json([programFixture({ id: 3, name: 'Tecnicatura en Diseño Gráfico' })])),
    http.get(`${API}/programs/:programId/cohorts`, () => HttpResponse.json([programCohortFixture({ id: 21, label: 'Agosto 2027' })])),
    http.post(`${API}/campaigns/:campaignId/activate`, () => activation ?? HttpResponse.json(campaign)),
  );
}

function renderDetail(route = '/director/crm/campanias/1') {
  return renderWithProviders(
    <Routes>
      <Route path="/director/crm/campanias/:campaignId" element={<CampaignDetail />} />
    </Routes>,
    { route },
  );
}

describe('CampaignDetail', () => {
  it('shows the definition, scope, validity and channels of the campaign', async () => {
    useCampaign();
    renderDetail();

    expect(await screen.findByText('Promo Diseño Gráfico 15 %')).toBeInTheDocument();
    expect(screen.getByText('15 %')).toBeInTheDocument();
    expect(screen.getByText('Tecnicatura en Diseño Gráfico')).toBeInTheDocument();
    expect(await screen.findByText('Agosto 2027')).toBeInTheDocument();
    expect(screen.getByText('Ficha del interesado, Oferta académica')).toBeInTheDocument();
    expect(screen.getByText('Vigente')).toBeInTheDocument();
  });

it('shows that a whole-career campaign has no single cohort', async () => {
  useCampaign({ campaign: campaignFixture({ programCohortId: null }) });
  renderDetail();

  expect(await screen.findByText('Todas las cohortes')).toBeInTheDocument();
});

  it('offers activation only for a draft to a user who can manage campaigns', async () => {
    useCampaign({ campaign: campaignFixture({ status: 'DRAFT' }), codes: ['crm.read_campaign'] });
    renderDetail();

    expect(await screen.findByText('Todavía no se difundió')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Activar campaña' })).not.toBeInTheDocument();
  });

  it('activates a draft after confirming the change in the dialog', async () => {
    const user = userEvent.setup();
    const activations = [];
    useCampaign({ campaign: campaignFixture({ status: 'DRAFT' }) });
    server.use(
      http.post(`${API}/campaigns/:campaignId/activate`, ({ params }) => {
        activations.push(params.campaignId);
        return HttpResponse.json(campaignFixture({ status: 'ACTIVE' }));
      }),
    );
    renderDetail();

    await user.click(await screen.findByRole('button', { name: 'Activar campaña' }));
    const dialog = await screen.findByRole('alertdialog');
    await user.click(within(dialog).getByRole('button', { name: 'Activar campaña' }));

    await waitFor(() => expect(activations).toEqual(['1']));
  });

  it('keeps the draft and explains the rejection when activation fails', async () => {
    const user = userEvent.setup();
    useCampaign({
      campaign: campaignFixture({ status: 'DRAFT' }),
      activation: HttpResponse.json(errorBody('CAMPAIGN_OUTSIDE_DEFINITION_WINDOW'), { status: 422 }),
    });
    renderDetail();

    await user.click(await screen.findByRole('button', { name: 'Activar campaña' }));
    const dialog = await screen.findByRole('alertdialog');
    await user.click(within(dialog).getByRole('button', { name: 'Activar campaña' }));

    await waitFor(() => expect(toastMock.error).toHaveBeenCalledWith('La vigencia de la campaña excede la ventana de inscripción de la definición.'));
    expect(screen.getAllByText('Borrador').length).toBeGreaterThan(0);
    expect(screen.queryByText('Vigente')).not.toBeInTheDocument();
  });
});
