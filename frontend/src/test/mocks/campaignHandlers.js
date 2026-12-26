import { http, HttpResponse } from 'msw';
import { applicableCampaignFixture, campaignPageFixture, campaignFixture } from '@/test/fixtures/campaigns';

const API = 'http://localhost:8080';

export const campaignHandlers = [
  http.get(`${API}/campaigns`, () => HttpResponse.json(campaignPageFixture([]))),
  http.get(`${API}/campaigns/applicable`, () => HttpResponse.json(applicableCampaignFixture())),
  http.get(`${API}/campaigns/applicable/by-programs`, () => HttpResponse.json([])),
  http.get(`${API}/campaigns/:campaignId`, () => HttpResponse.json(campaignFixture())),
  http.post(`${API}/campaigns`, () => HttpResponse.json(campaignFixture({ status: 'DRAFT' }), { status: 201 })),
  http.post(`${API}/campaigns/:campaignId/activate`, () => HttpResponse.json(campaignFixture())),
  http.get(`${API}/programs/:programId/cohorts`, () => HttpResponse.json([])),
];
