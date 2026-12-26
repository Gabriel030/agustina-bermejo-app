import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { campaignFixture, campaignPageFixture } from '@/test/fixtures/campaigns';
import { BroadcastWizard } from './BroadcastWizard';

vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: { id: 7 }, roles: ['DIRECTOR'] }) }));

const API = 'http://localhost:8080';
const CAMPAIGN_LABEL = 'Campaña';
const WITHOUT_RECIPIENTS_TEXT = 'Esta campaña todavía no tiene interesados atribuidos por comunicación.';
const EMPTY_REASON = 'No hay campañas vigentes para filtrar.';
const CATALOG_WITH_CAMPAIGNS = [
  { key: 'PROGRAM', parameters: [] },
  { key: 'OVERDUE_DEBT', parameters: [] },
  { key: 'CAMPAIGN', parameters: ['campaignId'] },
];
const CAMPAIGNS = [
  campaignFixture({ id: 7, name: 'Beca de ingreso 2027', status: 'ACTIVE' }),
  campaignFixture({ id: 8, name: 'Cierre de inscripción', status: 'DRAFT' }),
];
const PREVIEW = { total: 10, included: 8, excludedByReason: {}, sample: [] };
const EMPTY_PREVIEW = { total: 0, included: 0, excludedByReason: {}, sample: [] };

function givenBackend({
  permissions = ['crm.read_campaign'],
  catalog = CATALOG_WITH_CAMPAIGNS,
  campaigns = CAMPAIGNS,
  previewFor = () => PREVIEW,
  onPreview = () => {},
} = {}) {
  const permissionRequests = [];
  const campaignRequests = [];
  server.use(
    http.get(`${API}/me/permissions`, () => {
      permissionRequests.push(true);
      return HttpResponse.json({ permissionCodes: permissions });
    }),
    http.get('*/broadcasts/segment-catalog', () => HttpResponse.json(catalog)),
    http.get(`${API}/campaigns`, () => {
      campaignRequests.push(true);
      return HttpResponse.json(campaignPageFixture(campaigns));
    }),
    http.post('*/broadcasts/audience-preview', async ({ request }) => {
      const body = await request.json();
      onPreview(body);
      return HttpResponse.json(previewFor(body));
    }),
    http.get(`${API}/programs`, () => HttpResponse.json([])),
    http.get(`${API}/subjects`, () => HttpResponse.json([])),
  );
  return { permissionRequests, campaignRequests };
}

async function openAudienceStep() {
  window.localStorage.clear();
  renderWithProviders(<BroadcastWizard />);
  await userEvent.type(await screen.findByLabelText('Nombre interno'), 'Mesas');
  await userEvent.click(screen.getByRole('button', { name: 'Siguiente' }));
  await screen.findByRole('button', { name: 'Cursando' });
}

async function pickCampaign(name) {
  await waitFor(() => expect(screen.getByRole('combobox', { name: CAMPAIGN_LABEL })).toBeEnabled());
  await userEvent.click(screen.getByRole('combobox', { name: CAMPAIGN_LABEL }));
  await userEvent.click(await screen.findByRole('option', { name }));
}

describe('BroadcastWizard campaign filter', () => {
  beforeEach(() => {
    window.localStorage.clear();
  });

  it('offers each campaign in force with its status to a user who reads campaigns', async () => {
    givenBackend();
    await openAudienceStep();

    await waitFor(() => expect(screen.getByRole('combobox', { name: CAMPAIGN_LABEL })).toBeEnabled());
    await userEvent.click(screen.getByRole('combobox', { name: CAMPAIGN_LABEL }));

    expect(await screen.findByRole('option', { name: 'Beca de ingreso 2027 · Activa' })).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'Cierre de inscripción · Borrador' })).toBeInTheDocument();
  });

  it('sends the campaign criterion together with the other criteria', async () => {
    const previews = [];
    givenBackend({ onPreview: (body) => previews.push(body) });
    await openAudienceStep();

    await userEvent.click(screen.getByRole('button', { name: 'Cursando' }));
    await pickCampaign('Beca de ingreso 2027 · Activa');

    await waitFor(() =>
      expect(previews.at(-1).segmentSpec.criteria).toEqual([
        { key: 'ENROLLMENT_STATUS', value: 'IN_COURSE' },
        { key: 'CAMPAIGN', value: '7' },
      ]),
    );
  });

  it('hides the campaign filter when the segment catalog has no campaign segment', async () => {
    givenBackend({ catalog: [{ key: 'PROGRAM', parameters: [] }, { key: 'OVERDUE_DEBT', parameters: [] }] });
    await openAudienceStep();

    await screen.findByLabelText(/Con deuda vencida/);
    expect(screen.queryByRole('combobox', { name: CAMPAIGN_LABEL })).not.toBeInTheDocument();
  });

  it('hides the campaign filter and does not list campaigns for a user without campaign read permission', async () => {
    const { permissionRequests, campaignRequests } = givenBackend({ permissions: [] });
    await openAudienceStep();

    await screen.findByLabelText(/Con deuda vencida/);
    await waitFor(() => expect(permissionRequests).toHaveLength(1));
    expect(screen.queryByRole('combobox', { name: CAMPAIGN_LABEL })).not.toBeInTheDocument();
    expect(campaignRequests).toHaveLength(0);
  });

  it('disables the campaign filter and says why when no campaign is in force', async () => {
    givenBackend({ campaigns: [] });
    await openAudienceStep();

    expect(await screen.findByText(EMPTY_REASON)).toBeInTheDocument();
    const campaignCombobox = screen.getByRole('combobox', { name: CAMPAIGN_LABEL });
    expect(campaignCombobox).toBeDisabled();
    expect(campaignCombobox).toHaveAccessibleDescription(EMPTY_REASON);
  });

  it('warns and blocks continuing when the chosen campaign has no attributed recipients', async () => {
    givenBackend({ previewFor: (body) => (body.segmentSpec.criteria.some((item) => item.key === 'CAMPAIGN') ? EMPTY_PREVIEW : PREVIEW) });
    await openAudienceStep();

    await pickCampaign('Cierre de inscripción · Borrador');

    expect(await screen.findByText(WITHOUT_RECIPIENTS_TEXT)).toBeInTheDocument();
    const continueButton = screen.getByRole('button', { name: 'Siguiente' });
    expect(continueButton).toBeDisabled();
    expect(continueButton).toHaveAccessibleDescription(WITHOUT_RECIPIENTS_TEXT);
  });
});
