import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { campaignFixture, discountDefinitionFixture, programCohortFixture, programFixture } from '@/test/fixtures/campaigns';
import { CampaignCreate } from '@/features/crm/pages/CampaignCreate';
import { writeTabRole } from '@/lib/activeRole';

beforeEach(() => writeTabRole('DIRECTOR'));

vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));
const toastMock = vi.hoisted(() => ({ error: vi.fn(), success: vi.fn() }));
vi.mock('@/components/ui/toast-store', () => ({ toast: toastMock }));

const API = 'http://localhost:8080';
const MANAGER = ['crm.read_campaign', 'crm.manage_campaign'];

function useCatalog({ creations = [], activations = [] } = {}) {
  server.use(
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: MANAGER })),
    http.get(`${API}/discount-definitions`, () =>
      HttpResponse.json([
        discountDefinitionFixture({ id: 11, name: 'Promo Diseño Gráfico 15 %' }),
        discountDefinitionFixture({ id: 12, name: 'Beca completa', discountType: 'SCHOLARSHIP' }),
      ]),
    ),
    http.get(`${API}/programs`, () => HttpResponse.json([programFixture({ id: 3, name: 'Tecnicatura en Diseño Gráfico' })])),
    http.get(`${API}/programs/:programId/cohorts`, () => HttpResponse.json([programCohortFixture({ id: 21, label: 'Agosto 2027' })])),
    http.post(`${API}/campaigns`, async ({ request }) => {
      creations.push(await request.json());
      return HttpResponse.json(campaignFixture({ id: 7, status: 'DRAFT' }), { status: 201 });
    }),
    http.post(`${API}/campaigns/:campaignId/activate`, ({ params }) => {
      activations.push(params.campaignId);
      return HttpResponse.json(campaignFixture({ id: 7, status: 'ACTIVE' }));
    }),
    http.get(`${API}/campaigns/:campaignId`, () => HttpResponse.json(campaignFixture({ id: 7, status: 'DRAFT' }))),
  );
}

function renderCreate() {
  return renderWithProviders(
    <Routes>
      <Route path="/crm/campanias/nueva" element={<CampaignCreate />} />
      <Route path="/crm/campanias/:campaignId" element={<p>Detalle de la campaña</p>} />
    </Routes>,
    { route: '/crm/campanias/nueva' },
  );
}

async function fillCampaign(user) {
  await user.type(await screen.findByLabelText(/^Nombre/), 'Promo Diseño Gráfico Agosto 2027');
  await screen.findByRole('option', { name: 'Promoción de cohorte · Promo Diseño Gráfico 15 %' });
  await user.selectOptions(screen.getByLabelText(/^Definición/), '11');
  await screen.findByRole('option', { name: 'Tecnicatura en Diseño Gráfico' });
  await user.selectOptions(screen.getByLabelText(/^Carrera/), '3');
  await screen.findByRole('option', { name: 'Agosto 2027' });
  await user.selectOptions(screen.getByLabelText(/^Cohorte/), '21');
  await user.type(screen.getByLabelText('Fecha de inicio'), '01/04/2027');
  await user.type(screen.getByLabelText('Fecha de fin'), '30/06/2027');
  await user.click(screen.getByRole('checkbox', { name: /^Ficha del interesado/ }));
}

describe('CampaignCreate', () => {
  it('offers only the promotions and cohort entries of the catalog as definitions', async () => {
    useCatalog();
    renderCreate();

    expect(await screen.findByRole('option', { name: 'Promoción de cohorte · Promo Diseño Gráfico 15 %' })).toBeInTheDocument();
    expect(screen.queryByRole('option', { name: /Beca completa/ })).not.toBeInTheDocument();
  });

  it('blocks the save and explains the missing fields without sending anything', async () => {
    const user = userEvent.setup();
    const creations = [];
    useCatalog({ creations });
    renderCreate();

    await user.click(await screen.findByRole('button', { name: 'Guardar borrador' }));

    expect(await screen.findByText('Ingresá un nombre para la campaña.')).toBeInTheDocument();
    expect(screen.getByText('Elegí al menos un canal de difusión.')).toBeInTheDocument();
    expect(creations).toEqual([]);
  });

  it('saves a draft with the campaign terms and opens its detail', async () => {
    const user = userEvent.setup();
    const creations = [];
    useCatalog({ creations });
    renderCreate();

    await fillCampaign(user);
    await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));

    expect(await screen.findByText('Detalle de la campaña')).toBeInTheDocument();
    expect(creations).toEqual([
      {
        name: 'Promo Diseño Gráfico Agosto 2027',
        discountDefinitionId: 11,
        programId: 3,
        programCohortId: 21,
        validFrom: '2027-04-01',
        validTo: '2027-06-30',
        channels: ['PROSPECT_CARD'],
      },
    ]);
  });

it('saves a whole-career campaign without a cohort', async () => {
  const user = userEvent.setup();
  const creations = [];
  useCatalog({ creations });
  renderCreate();

  await screen.findByRole('option', { name: 'Promoción de cohorte · Promo Diseño Gráfico 15 %' });
  await user.type(screen.getByLabelText(/^Nombre/), 'Promo toda la carrera');
  await user.selectOptions(screen.getByLabelText(/^Definición/), '11');
  await user.click(screen.getByRole('radio', { name: /^Toda la carrera/ }));
  await screen.findByRole('option', { name: 'Tecnicatura en Diseño Gráfico' });
  await user.selectOptions(screen.getByLabelText(/^Carrera/), '3');
  expect(screen.queryByLabelText(/^Cohorte/)).not.toBeInTheDocument();
  await user.type(screen.getByLabelText('Fecha de inicio'), '01/04/2027');
  await user.type(screen.getByLabelText('Fecha de fin'), '30/06/2027');
  await user.click(screen.getByRole('checkbox', { name: /^Ficha del interesado/ }));
  await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));

  expect(await screen.findByText('Detalle de la campaña')).toBeInTheDocument();
  expect(creations[0]).toMatchObject({ programId: 3, programCohortId: null });
});

  it('saves the campaign and activates it right away', async () => {
    const user = userEvent.setup();
    const activations = [];
    useCatalog({ activations });
    renderCreate();

    await fillCampaign(user);
    await user.click(screen.getByRole('button', { name: 'Guardar y activar' }));

    expect(await screen.findByText('Detalle de la campaña')).toBeInTheDocument();
    await waitFor(() => expect(activations).toEqual(['7']));
  });
});
