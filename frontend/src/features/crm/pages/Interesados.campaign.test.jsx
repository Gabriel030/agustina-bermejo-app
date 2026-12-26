import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { delay, http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { applicableCampaignFixture } from '@/test/fixtures/campaigns';
import { Interesados } from '@/features/crm/pages/Interesados';

vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));
vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { id: 7, nombre: 'Lucía', apellido: 'Paz' } }),
}));

const API = 'http://localhost:8080';
const CAMPAIGN_READER = ['enrollment.read_prospects', 'crm.read_campaign'];
const LOADING_LABEL = 'Cargando campaña';
const prospect = {
  id: 11,
  personId: 111,
  nombre: 'Ana',
  apellido: 'Gómez',
  email: 'ana@example.com',
  telefono: '1155550000',
  emailVerified: true,
  registeredAt: '2026-12-01T10:00:00Z',
  missingDocuments: [],
  stage: 'NEW',
  source: 'WEB',
  assignedPersonId: null,
  assignedPersonName: null,
  lossReason: null,
  followUpVersion: 0,
  lastContactAt: null,
  nextTaskDueDate: null,
};
const facets = {
  total: 1,
  stage: [{ value: 'NEW', count: 1 }],
  source: [{ value: 'WEB', count: 1 }],
  assignee: [{ personId: null, label: null, count: 1 }],
  assigneeTruncated: false,
  lastContact: [{ value: 'NEVER', count: 1 }],
};
const emptyPage = { items: [], page: 0, size: 5, totalElements: 0 };

function followUpWith(patch) {
  return { studentId: 11, stage: 'NEW', source: 'WEB', lossReason: null, assignedPersonId: null, assignedPersonName: null, version: 0, updatedAt: '2026-12-01T10:00:00Z', ...patch };
}

function givenProspectFollowUp({ permissions = CAMPAIGN_READER, followUp = followUpWith({ programId: 3, programCohortId: 21 }) } = {}) {
  const campaignRequests = [];
  server.use(
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: permissions })),
    http.get(`${API}/prospects/assignable-staff`, () => HttpResponse.json([])),
    http.get(`${API}/prospects`, () => HttpResponse.json({ items: [prospect], page: 0, size: 20, totalElements: 1 })),
    http.get(`${API}/prospects/facets`, () => HttpResponse.json(facets)),
    http.get(`${API}/prospects/:id/follow-up`, () => HttpResponse.json(followUp)),
    http.get(`${API}/prospects/:id/contacts`, () => HttpResponse.json(emptyPage)),
    http.get(`${API}/prospects/:id/tasks`, () => HttpResponse.json(emptyPage)),
  );
  return campaignRequests;
}

function givenApplicableCampaigns(handler) {
  server.use(http.get(`${API}/campaigns/applicable`, handler));
}

async function openProspectPanel() {
  await userEvent.click(await screen.findByText('Gómez, Ana'));
  return screen.findByRole('dialog');
}

describe('Interesados prospect campaign banner', () => {
  it('shows the best campaign for the program and cohort the prospect is applying to', async () => {
    givenProspectFollowUp();
    givenApplicableCampaigns(({ request }) => {
      const cohortId = new URL(request.url).searchParams.get('cohortId');
      const programId = new URL(request.url).searchParams.get('programId');
      return HttpResponse.json(applicableCampaignFixture({ name: `Campaña ${programId}-${cohortId}` }));
    });
    renderWithProviders(<Interesados />, { route: '/preceptor/crm/interesados' });

    const panel = await openProspectPanel();

    expect(await within(panel).findByText('Campaña de mayor beneficio: Campaña 3-21')).toBeInTheDocument();
    expect(within(panel).getByText(/Aplica a esta carrera y cohorte; verla no la cuenta como alcanzada\./)).toBeInTheDocument();
  });

  it('renders no banner and does not look up campaigns when the prospect has no program of interest', async () => {
    givenProspectFollowUp({ followUp: followUpWith({ programId: null, programCohortId: null }) });
    const campaignRequests = [];
    givenApplicableCampaigns(() => {
      campaignRequests.push(true);
      return HttpResponse.json(applicableCampaignFixture());
    });
    renderWithProviders(<Interesados />, { route: '/preceptor/crm/interesados' });

    const panel = await openProspectPanel();
    expect(await within(panel).findByLabelText('Etapa')).toHaveValue('NEW');
    expect(campaignRequests).toHaveLength(0);
    expect(within(panel).queryByText(/Campaña de mayor beneficio/)).not.toBeInTheDocument();
    expect(within(panel).queryByRole('status', { name: LOADING_LABEL })).not.toBeInTheDocument();
  });

  it('renders no banner and does not look up campaigns for a user without campaign read permission', async () => {
    givenProspectFollowUp({ permissions: ['enrollment.read_prospects'] });
    const campaignRequests = [];
    givenApplicableCampaigns(() => {
      campaignRequests.push(true);
      return HttpResponse.json(applicableCampaignFixture());
    });
    renderWithProviders(<Interesados />, { route: '/preceptor/crm/interesados' });

    const panel = await openProspectPanel();
    expect(await within(panel).findByLabelText('Etapa')).toHaveValue('NEW');
    expect(campaignRequests).toHaveLength(0);
    expect(within(panel).queryByText(/Campaña de mayor beneficio/)).not.toBeInTheDocument();
  });

  it('shows the empty message when no campaign applies to the prospect program and cohort', async () => {
    givenProspectFollowUp();
    givenApplicableCampaigns(() => new HttpResponse(null, { status: 204 }));
    renderWithProviders(<Interesados />, { route: '/preceptor/crm/interesados' });

    const panel = await openProspectPanel();
    expect(await within(panel).findByText('No hay campañas activas para esta carrera y cohorte.')).toBeInTheDocument();
  });

  it('shows a loading placeholder while the campaign is being looked up', async () => {
    givenProspectFollowUp();
    givenApplicableCampaigns(async () => {
      await delay('infinite');
      return HttpResponse.json(applicableCampaignFixture());
    });
    renderWithProviders(<Interesados />, { route: '/preceptor/crm/interesados' });

    const panel = await openProspectPanel();
    expect(await within(panel).findByRole('status', { name: LOADING_LABEL })).toBeInTheDocument();
  });

  it('hides the banner without an error message when the lookup is forbidden', async () => {
    givenProspectFollowUp();
    givenApplicableCampaigns(() => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 }));
    renderWithProviders(<Interesados />, { route: '/preceptor/crm/interesados' });

    const panel = await openProspectPanel();
    await within(panel).findByLabelText('Etapa');
    await waitFor(() => expect(within(panel).queryByRole('status', { name: LOADING_LABEL })).not.toBeInTheDocument());
    expect(within(panel).queryByText('No pudimos consultar las campañas')).not.toBeInTheDocument();
    expect(within(panel).queryByText(/Campaña de mayor beneficio/)).not.toBeInTheDocument();
  });
});
