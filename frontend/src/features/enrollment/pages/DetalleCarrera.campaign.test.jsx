import { describe, expect, it } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { delay, http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { applicableCampaignFixture } from '@/test/fixtures/campaigns';
import { errorBody } from '@/test/fixtures/errors';
import { DetalleCarrera } from '@/features/enrollment/pages/DetalleCarrera';

const API = 'http://localhost:8080';
const CAMPAIGN_READER = ['crm.read_campaign'];
const COHORTS = [
  { id: 1, programId: 1, label: 'Marzo 2027', admissionOpen: true },
  { id: 2, programId: 1, label: 'Agosto 2027', admissionOpen: true },
];
const LOADING_LABEL = 'Cargando campaña';
const BEST_CAMPAIGN_TITLE = /Campaña de mayor beneficio/;

function renderDetalle() {
  return renderWithProviders(
    <Routes>
      <Route path="/catalogo/carreras/:id" element={<DetalleCarrera />} />
    </Routes>,
    { route: '/catalogo/carreras/1', withAuth: true },
  );
}

function givenPermissions(codes) {
  const permissionRequests = [];
  server.use(
    http.get(`${API}/me/permissions`, () => {
      permissionRequests.push(true);
      return HttpResponse.json({ permissionCodes: codes });
    }),
    http.get(`${API}/programs/1/cohorts`, () => HttpResponse.json(COHORTS)),
  );
  return permissionRequests;
}

describe('DetalleCarrera campaign banner', () => {
  it('shows the best applicable campaign with its validity to a user who reads campaigns', async () => {
    givenPermissions(CAMPAIGN_READER);
    server.use(
      http.get(`${API}/campaigns/applicable`, () =>
        HttpResponse.json(applicableCampaignFixture({ name: 'Beca de ingreso 2027', validTo: '2027-04-30' })),
      ),
    );
    renderDetalle();

    expect(await screen.findByText('Campaña de mayor beneficio: Beca de ingreso 2027')).toBeInTheDocument();
    expect(screen.getByText(/Aplica a esta cohorte\. Vigente hasta el 30 .* 2027\./)).toBeInTheDocument();
  });

  it('asks again for the campaign of the cohort picked in the cohort selector', async () => {
    givenPermissions(CAMPAIGN_READER);
    server.use(
      http.get(`${API}/campaigns/applicable`, ({ request }) => {
        const cohortId = new URL(request.url).searchParams.get('cohortId');
        return HttpResponse.json(applicableCampaignFixture({ name: cohortId === '2' ? 'Matrícula bonificada' : 'Beca de ingreso 2027' }));
      }),
    );
    renderDetalle();

    expect(await screen.findByText(/Beca de ingreso 2027/)).toBeInTheDocument();
    await userEvent.selectOptions(screen.getByLabelText('Cohorte'), 'Agosto 2027');

    expect(await screen.findByText('Campaña de mayor beneficio: Matrícula bonificada')).toBeInTheDocument();
  });

  it('shows the empty message when no campaign applies to the cohort', async () => {
    givenPermissions(CAMPAIGN_READER);
    server.use(http.get(`${API}/campaigns/applicable`, () => new HttpResponse(null, { status: 204 })));
    renderDetalle();

    expect(await screen.findByText('No hay campañas activas para esta carrera y cohorte.')).toBeInTheDocument();
    expect(screen.queryByText(BEST_CAMPAIGN_TITLE)).not.toBeInTheDocument();
  });

  it('shows a loading placeholder while the applicable campaign is being looked up', async () => {
    givenPermissions(CAMPAIGN_READER);
    server.use(
      http.get(`${API}/campaigns/applicable`, async () => {
        await delay('infinite');
        return HttpResponse.json(applicableCampaignFixture());
      }),
    );
    renderDetalle();

    expect(await screen.findByRole('status', { name: LOADING_LABEL })).toBeInTheDocument();
  });

  it('shows an error with a retry action and recovers when the user retries', async () => {
    givenPermissions(CAMPAIGN_READER);
    let attempts = 0;
    server.use(
      http.get(`${API}/campaigns/applicable`, () => {
        attempts += 1;
        if (attempts === 1) return HttpResponse.json(errorBody('INVALID_PARAMETER'), { status: 400 });
        return HttpResponse.json(applicableCampaignFixture({ name: 'Beca de ingreso 2027' }));
      }),
    );
    renderDetalle();

    expect(await screen.findByText('No pudimos consultar las campañas')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Campaña de mayor beneficio: Beca de ingreso 2027')).toBeInTheDocument();
    expect(screen.queryByText('No pudimos consultar las campañas')).not.toBeInTheDocument();
  });

  it('renders no banner and does not look up campaigns for a user without campaign read permission', async () => {
    const permissionRequests = givenPermissions([]);
    const campaignRequests = [];
    server.use(
      http.get(`${API}/campaigns/applicable`, () => {
        campaignRequests.push(true);
        return HttpResponse.json(applicableCampaignFixture());
      }),
    );
    renderDetalle();

    expect(await screen.findByText('Carrera de prueba')).toBeInTheDocument();
    await waitFor(() => expect(permissionRequests).toHaveLength(1));
    expect(campaignRequests).toHaveLength(0);
    expect(screen.queryByRole('status', { name: LOADING_LABEL })).not.toBeInTheDocument();
    expect(screen.queryByText(BEST_CAMPAIGN_TITLE)).not.toBeInTheDocument();
    expect(screen.queryByLabelText('Cohorte')).not.toBeInTheDocument();
  });

  it('hides the banner without an error message when the campaign lookup is forbidden', async () => {
    givenPermissions(CAMPAIGN_READER);
    server.use(http.get(`${API}/campaigns/applicable`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderDetalle();

    await screen.findByRole('status', { name: LOADING_LABEL });
    await waitFor(() => expect(screen.queryByRole('status', { name: LOADING_LABEL })).not.toBeInTheDocument());
    expect(screen.queryByText('No pudimos consultar las campañas')).not.toBeInTheDocument();
    expect(screen.queryByText(BEST_CAMPAIGN_TITLE)).not.toBeInTheDocument();
  });
});
