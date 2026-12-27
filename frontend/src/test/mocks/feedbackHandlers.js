import { http, HttpResponse } from 'msw';
import { errorBody } from '@/test/fixtures/errors';

const API = 'http://localhost:8080';

const FEEDBACK = `${API}/feedback`;
const FEEDBACK_CONFIG = `${API}/me/feedback-config`;

const failure = (status, code, options) => HttpResponse.json(errorBody(code, options), { status });

export const feedbackConfig = (overrides = {}) => ({
  enabled: true,
  maxImages: 3,
  maxImageBytes: 5 * 1024 * 1024,
  maxTotalBytes: 10 * 1024 * 1024,
  titleMax: 120,
  detailMax: 4000,
  ...overrides,
});

export const feedbackReceipt = (overrides = {}) => ({ id: '0b9f6a52-5f0a-4b53-9a52-9a7d1d2f3c10', status: 'PENDING', ...overrides });

export const feedbackConfigEnabledHandler = http.get(FEEDBACK_CONFIG, () => HttpResponse.json(feedbackConfig()));

export const feedbackConfigDisabledHandler = http.get(FEEDBACK_CONFIG, () => HttpResponse.json(feedbackConfig({ enabled: false })));

export const feedbackConfigForbiddenHandler = http.get(FEEDBACK_CONFIG, () => failure(403, 'FORBIDDEN'));

export const submitFeedbackCreatedHandler = http.post(FEEDBACK, () => HttpResponse.json(feedbackReceipt(), { status: 201 }));

export const submitFeedbackAlreadyReceivedHandler = http.post(FEEDBACK, () => HttpResponse.json(feedbackReceipt(), { status: 200 }));

export const submitFeedbackDisabledHandler = http.post(FEEDBACK, () => new HttpResponse(null, { status: 404 }));

export const submitFeedbackInvalidHandler = http.post(FEEDBACK, () => failure(400, 'FEEDBACK_INVALID', { details: { field: 'title' } }));

export const submitFeedbackAttachmentTooLargeHandler = http.post(FEEDBACK, () => failure(413, 'FEEDBACK_ATTACHMENT_TOO_LARGE'));

export const submitFeedbackAttachmentTypeUnsupportedHandler = http.post(FEEDBACK, () => failure(415, 'FEEDBACK_ATTACHMENT_TYPE_UNSUPPORTED'));

export const submitFeedbackTooManyAttachmentsHandler = http.post(FEEDBACK, () => failure(422, 'FEEDBACK_TOO_MANY_ATTACHMENTS'));

export const submitFeedbackRateLimitedHandler = http.post(FEEDBACK, () =>
  HttpResponse.json(errorBody('FEEDBACK_RATE_LIMITED', { retryable: true }), { status: 429, headers: { 'Retry-After': '3600' } }),
);

export const submitFeedbackBacklogFullHandler = http.post(FEEDBACK, () =>
  HttpResponse.json(errorBody('FEEDBACK_BACKLOG_FULL', { retryable: true }), { status: 429, headers: { 'Retry-After': '60' } }),
);

export const submitFeedbackForbiddenHandler = http.post(FEEDBACK, () => failure(403, 'FORBIDDEN'));

export const feedbackHandlers = [feedbackConfigEnabledHandler, submitFeedbackCreatedHandler];
