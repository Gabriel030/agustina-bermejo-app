import { describe, expect, it } from 'vitest';
import { server } from './server';
import * as states from './feedbackHandlers';

const API = 'http://localhost:8080';

const submit = () => fetch(`${API}/feedback`, { method: 'POST', body: new FormData() });

describe('feedback default handlers', () => {
  it('configDefaultsToEnabledWithTheBackendLimits', async () => {
    const response = await fetch(`${API}/me/feedback-config`);
    expect(response.status).toBe(200);
    expect(await response.json()).toEqual({
      enabled: true,
      maxImages: 3,
      maxImageBytes: 5242880,
      maxTotalBytes: 10485760,
      titleMax: 120,
      detailMax: 4000,
    });
  });

  it('submitDefaultsToCreatedWithAPendingReceipt', async () => {
    const response = await submit();
    expect(response.status).toBe(201);
    expect(await response.json()).toEqual(states.feedbackReceipt());
  });

  it('configCanBeSwitchedOffLikeAnInstallationWithFeedbackDisabled', async () => {
    server.use(states.feedbackConfigDisabledHandler);
    const response = await fetch(`${API}/me/feedback-config`);
    expect((await response.json()).enabled).toBe(false);
  });

  it.each([
    [states.submitFeedbackInvalidHandler, 400, 'FEEDBACK_INVALID'],
    [states.submitFeedbackAttachmentTooLargeHandler, 413, 'FEEDBACK_ATTACHMENT_TOO_LARGE'],
    [states.submitFeedbackAttachmentTypeUnsupportedHandler, 415, 'FEEDBACK_ATTACHMENT_TYPE_UNSUPPORTED'],
    [states.submitFeedbackTooManyAttachmentsHandler, 422, 'FEEDBACK_TOO_MANY_ATTACHMENTS'],
    [states.submitFeedbackRateLimitedHandler, 429, 'FEEDBACK_RATE_LIMITED'],
    [states.submitFeedbackBacklogFullHandler, 429, 'FEEDBACK_BACKLOG_FULL'],
  ])('submitErrorStatesCarryTheContractStatusAndCode', async (handler, status, code) => {
    server.use(handler);
    const response = await submit();
    expect(response.status).toBe(status);
    expect((await response.json()).code).toBe(code);
  });

  it('rateLimitedSubmitCarriesRetryAfter', async () => {
    server.use(states.submitFeedbackRateLimitedHandler);
    const response = await submit();
    expect(response.headers.get('Retry-After')).toBe('3600');
  });

  it('disabledInstallationAnswersNotFoundWithoutBody', async () => {
    server.use(states.submitFeedbackDisabledHandler);
    const response = await submit();
    expect(response.status).toBe(404);
    expect(await response.text()).toBe('');
  });
});
