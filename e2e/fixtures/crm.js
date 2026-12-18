import { expect } from '@playwright/test';
import { BackendApi } from './api.js';

export const SEEDED_LEADS = 7;
export const SEEDED_BUDGETS = 4;
export const SEED_WAIT_MS = 900_000;

const ACTIVE_STAGES = ['NEW', 'CONTACTED', 'MEETING', 'DOCUMENTATION', 'APPLICATION_SUBMITTED'];

export async function waitForCrmSeed(request) {
  await expect
    .poll(
      async () => {
        try {
          const administrative = await BackendApi.as(request, 'administrativo');
          const director = await BackendApi.as(request, 'director');
          const prospects = await administrative.get('/prospects?page=0&size=50');
          const budgets = await director.get('/discount-budgets?page=0&size=20');
          return (prospects.body?.items?.length ?? 0) >= SEEDED_LEADS && (budgets.body?.items?.length ?? 0) >= SEEDED_BUDGETS;
        } catch {
          return false;
        }
      },
      { timeout: SEED_WAIT_MS, intervals: [5_000] },
    )
    .toBe(true);
}

export function uniqueSuffix() {
  return Date.now().toString(36).toUpperCase();
}

export function todayIso() {
  return new Date().toLocaleDateString('en-CA');
}

export async function findProspectByLastName(api, lastName) {
  const { body } = await api.get(`/prospects?page=0&size=10&search=${encodeURIComponent(lastName)}`);
  return body.items.find((prospect) => prospect.apellido === lastName);
}

export async function activeProspectCount(api) {
  const { body } = await api.get('/prospects/summary');
  return ACTIVE_STAGES.reduce((sum, stage) => sum + (body.byStage.find((entry) => entry.stage === stage)?.total ?? 0), 0);
}

export async function acceptInstitutionalNotices(api) {
  await api.put('/me/contact-consents', { channel: 'EMAIL', category: 'INSTITUTIONAL', granted: true });
}
