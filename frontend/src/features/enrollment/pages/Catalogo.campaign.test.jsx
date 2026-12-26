import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { installFixedClock } from '@/test/fixedClock';
import { errorBody } from '@/test/fixtures/errors';
import { applicableCampaignFixture, programApplicableCampaignsFixture } from '@/test/fixtures/campaigns';
import { Catalogo } from '@/features/enrollment/pages/Catalogo';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ roles: ['DIRECTOR'] }),
}));

installFixedClock();

const API = 'http://localhost:8080';
const CAMPAIGN_READER = ['crm.read_campaign'];
const withCampaign = { id: 1, name: 'Licenciatura en Administración', area: 'BUSINESS_ADMINISTRATION', level: 'BACHELOR', totalYears: 4, teachingMode: 'IN_PERSON', catalogPublishedAt: '2026-11-01T15:00:00Z' };
const withoutCampaign = { id: 3, name: 'Licenciatura en Diseño de Experiencias', area: 'DESIGN', level: 'BACHELOR', totalYears: 4, teachingMode: 'IN_PERSON', catalogPublishedAt: '2026-11-01T15:00:00Z' };

function cardOf(programName) {
  return screen.getByRole('heading', { name: programName, level: 3 }).closest('li');
}

function givenCatalog({ permissions = CAMPAIGN_READER, rows = [], onByPrograms = () => {} } = {}) {
  server.use(
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: permissions })),
    http.get(`${API}/programs`, () => HttpResponse.json([withCampaign, withoutCampaign])),
    http.get(`${API}/courses`, () => HttpResponse.json([])),
    http.get(`${API}/programs/:id/cohorts`, () => HttpResponse.json([])),
    http.get(`${API}/informative-sessions`, () => HttpResponse.json([])),
    http.get(`${API}/campaigns/applicable/by-programs`, ({ request }) => {
      onByPrograms(new URL(request.url).searchParams.getAll('programIds'));
      return HttpResponse.json(programApplicableCampaignsFixture(rows));
    }),
  );
}

function renderCatalogo() {
  return renderWithProviders(
    <Routes>
      <Route path="/catalogo" element={<Catalogo />} />
    </Routes>,
    { route: '/catalogo' },
  );
}

describe('Catalogo campaign badges', () => {
  it('shows the best campaign on the card of each program that has one', async () => {
    givenCatalog({
      rows: [{ programId: 1, campaign: applicableCampaignFixture({ name: 'Beca de ingreso 2027' }) }],
    });
    renderCatalogo();

    await screen.findByRole('heading', { name: withCampaign.name, level: 3 });
    expect(await within(cardOf(withCampaign.name)).findByText('Campaña: Beca de ingreso 2027')).toBeInTheDocument();
  });

  it('asks once for the campaigns of every program on the page', async () => {
    const requests = [];
    givenCatalog({ onByPrograms: (programIds) => requests.push(programIds) });
    renderCatalogo();

    await screen.findByRole('heading', { name: withoutCampaign.name, level: 3 });
    await waitFor(() => expect(requests).toEqual([['1', '3']]));
  });

  it('shows no campaign mark on a program without a campaign', async () => {
    givenCatalog({
      rows: [{ programId: 1, campaign: applicableCampaignFixture({ name: 'Beca de ingreso 2027' }) }],
    });
    renderCatalogo();

    await screen.findByRole('heading', { name: withoutCampaign.name, level: 3 });
    expect(await within(cardOf(withCampaign.name)).findByText('Campaña: Beca de ingreso 2027')).toBeInTheDocument();
    expect(within(cardOf(withoutCampaign.name)).queryByText(/Campaña:/)).not.toBeInTheDocument();
  });

  it('keeps the cards, shows a discreet note and retries when the campaigns cannot be loaded', async () => {
    givenCatalog();
    let attempts = 0;
    server.use(
      http.get(`${API}/campaigns/applicable/by-programs`, () => {
        attempts += 1;
        if (attempts === 1) return HttpResponse.json(errorBody('INVALID_PARAMETER'), { status: 400 });
        return HttpResponse.json(programApplicableCampaignsFixture([{ programId: 1, campaign: applicableCampaignFixture({ name: 'Beca de ingreso 2027' }) }]));
      }),
    );
    renderCatalogo();

    expect(await screen.findByText('No pudimos cargar las campañas.')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: withCampaign.name, level: 3 })).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await within(cardOf(withCampaign.name)).findByText('Campaña: Beca de ingreso 2027')).toBeInTheDocument();
    expect(screen.queryByText('No pudimos cargar las campañas.')).not.toBeInTheDocument();
  });

  it('shows no campaign marks and asks for none without campaign read permission', async () => {
    const requests = [];
    givenCatalog({ permissions: [], onByPrograms: (programIds) => requests.push(programIds) });
    renderCatalogo();

    await screen.findByRole('heading', { name: withCampaign.name, level: 3 });
    expect(screen.queryByText(/Campaña:/)).not.toBeInTheDocument();
    expect(requests).toHaveLength(0);
  });
});
