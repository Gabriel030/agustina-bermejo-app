import { describe, expect, it } from 'vitest';
import { server } from './server';
import * as states from './onboardingHandlers';

const API = 'http://localhost:8080';
const json = { 'Content-Type': 'application/json' };

async function call(method, path, body) {
  const response = await fetch(`${API}${path}`, { method, headers: json, body: body === undefined ? undefined : JSON.stringify(body) });
  const text = await response.text();
  return { status: response.status, body: text ? JSON.parse(text) : undefined };
}

describe('onboarding default handlers', () => {
  it('setupStatusDefaultsToANewInstituteWithEveryStepPending', async () => {
    const { status, body } = await call('GET', '/onboarding/setup-status');
    expect(status).toBe(200);
    expect(body.steps.map((step) => step.id)).toEqual(states.SETUP_STEP_IDS);
    expect(body.steps.every((step) => step.done === false && step.count === 0)).toBe(true);
    expect(body.billingMode).toBe('FULL');
  });

  it('uiStateIsMissingByDefaultAndTheSaveEchoesTheValue', async () => {
    const missing = await call('GET', '/me/ui-state/onboarding.primeros-pasos');
    expect(missing.status).toBe(404);
    expect(missing.body.code).toBe('UI_STATE_NOT_FOUND');
    const saved = await call('PUT', '/me/ui-state/onboarding.primeros-pasos', { value: { seenAt: '2026-12-01T10:00:00Z', dismissed: true } });
    expect(saved.status).toBe(200);
    expect(saved.body.key).toBe('onboarding.primeros-pasos');
    expect(saved.body.value.dismissed).toBe(true);
  });
});

describe('onboarding state handlers', () => {
  const cases = [
    ['setupStatusNewInstituteHandler', 'GET', '/onboarding/setup-status', 200, (body) => body.steps.filter((step) => step.done).length, 0],
    ['setupStatusHalfwayHandler', 'GET', '/onboarding/setup-status', 200, (body) => body.steps.filter((step) => step.done).length, 5],
    ['setupStatusCompleteHandler', 'GET', '/onboarding/setup-status', 200, (body) => body.steps.filter((step) => step.done).length, 15],
    ['setupStatusBillingOffHandler', 'GET', '/onboarding/setup-status', 200, (body) => body.billingMode, 'OFF'],
    ['setupStatusForbiddenHandler', 'GET', '/onboarding/setup-status', 403, (body) => body.code, 'FORBIDDEN'],
    ['uiStateMissingHandler', 'GET', '/me/ui-state/onboarding.primeros-pasos', 404, (body) => body.code, 'UI_STATE_NOT_FOUND'],
    ['uiStateSavedHandler', 'GET', '/me/ui-state/onboarding.primeros-pasos', 200, (body) => body.value.dismissed, true],
    ['uiStateErrorHandler', 'GET', '/me/ui-state/onboarding.primeros-pasos', 500, (body) => body.code, 'INTERNAL_ERROR'],
    ['uiStateSaveErrorHandler', 'PUT', '/me/ui-state/onboarding.primeros-pasos', 500, (body) => body.code, 'INTERNAL_ERROR'],
  ];

  it.each(cases)('%s answers against the contract', async (name, method, path, status, pick, expected) => {
    server.use(states[name]);
    const response = await call(method, path, method === 'PUT' ? { value: { dismissed: true } } : undefined);
    expect(response.status).toBe(status);
    expect(pick(response.body)).toEqual(expected);
  });
});
