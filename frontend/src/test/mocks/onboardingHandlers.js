import { http, HttpResponse } from 'msw';
import { errorBody } from '@/test/fixtures/errors';

const API = 'http://localhost:8080';

export const SETUP_STEP_IDS = ['team', 'holidays', 'subjects', 'program', 'plan', 'people', 'term', 'rooms', 'cohort', 'cycle', 'approve', 'eval', 'prec', 'open', 'import'];

const failure = (status, code) => HttpResponse.json(errorBody(code), { status });

export const setupStatus = ({ doneIds = [], counts = {}, billingMode = 'FULL' } = {}) => ({
  steps: SETUP_STEP_IDS.map((id) => ({ id, done: doneIds.includes(id), count: counts[id] ?? 0 })),
  billingMode,
});

export const uiState = (key, value = { seenAt: '2026-12-01T10:00:00Z', dismissed: false }, updatedAt = '2026-12-01T10:00:00Z') => ({
  key,
  value,
  updatedAt,
});

const SETUP_STATUS = `${API}/onboarding/setup-status`;
const UI_STATE = `${API}/me/ui-state/:key`;

export const setupStatusNewInstituteHandler = http.get(SETUP_STATUS, () => HttpResponse.json(setupStatus()));

export const setupStatusHalfwayHandler = http.get(SETUP_STATUS, () =>
  HttpResponse.json(
    setupStatus({
      doneIds: ['team', 'holidays', 'subjects', 'program', 'plan'],
      counts: { team: 3, holidays: 6, subjects: 12, program: 1, plan: 1 },
    }),
  ),
);

export const setupStatusCompleteHandler = http.get(SETUP_STATUS, () =>
  HttpResponse.json(
    setupStatus({
      doneIds: SETUP_STEP_IDS,
      counts: Object.fromEntries(SETUP_STEP_IDS.map((id, index) => [id, index + 1])),
    }),
  ),
);

export const setupStatusBillingOffHandler = http.get(SETUP_STATUS, () =>
  HttpResponse.json(setupStatus({ doneIds: ['team'], counts: { team: 2 }, billingMode: 'OFF' })),
);

export const setupStatusForbiddenHandler = http.get(SETUP_STATUS, () => failure(403, 'FORBIDDEN'));

export const uiStateMissingHandler = http.get(UI_STATE, () => failure(404, 'UI_STATE_NOT_FOUND'));

export const uiStateSavedHandler = http.get(UI_STATE, ({ params }) =>
  HttpResponse.json(uiState(params.key, { seenAt: '2026-12-01T10:00:00Z', dismissed: true })),
);

export const uiStateErrorHandler = http.get(UI_STATE, () => failure(500, 'INTERNAL_ERROR'));

export const uiStateSaveErrorHandler = http.put(UI_STATE, () => failure(500, 'INTERNAL_ERROR'));

export const onboardingHandlers = [
  setupStatusNewInstituteHandler,
  uiStateMissingHandler,
  http.put(UI_STATE, async ({ params, request }) => {
    const body = await request.json().catch(() => ({}));
    return HttpResponse.json(uiState(params.key, body.value ?? {}, '2026-12-01T10:05:00Z'));
  }),
];
