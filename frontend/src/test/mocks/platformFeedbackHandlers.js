import { http, HttpResponse } from 'msw';
import { errorBody } from '@/test/fixtures/errors';
import { FEEDBACK_ID, platformFeedbackDetail, platformFeedbackNote, platformFeedbackPage } from '@/test/fixtures/platformFeedback';

const API = 'http://localhost:8080';

const LIST = `${API}/platform/feedback`;
const EXPORT = `${API}/platform/feedback/export`;
const DETAIL = `${API}/platform/feedback/:id`;
const STATUS = `${API}/platform/feedback/:id/status`;
const NOTES = `${API}/platform/feedback/:id/notes`;
const ATTACHMENT = `${API}/platform/feedback/:id/attachments/:position`;

const PNG_BYTES = Uint8Array.from([137, 80, 78, 71, 13, 10, 26, 10]);

const failure = (status, code) => HttpResponse.json(errorBody(code), { status });

export const platformFeedbackListHandler = (page = platformFeedbackPage()) => http.get(LIST, () => HttpResponse.json(page));

export const platformFeedbackListForbiddenHandler = http.get(LIST, () => failure(403, 'FORBIDDEN'));

export const platformFeedbackListFailingHandler = http.get(LIST, () => failure(500, 'INTERNAL_ERROR'));

export const platformFeedbackDetailHandler = (detail = platformFeedbackDetail()) => http.get(DETAIL, () => HttpResponse.json(detail));

export const platformFeedbackStatusHandler = http.put(STATUS, async ({ request }) => {
  const { status = 'SEEN' } = await request.json().catch(() => ({}));
  return HttpResponse.json({ id: FEEDBACK_ID, status, statusChangedAt: '2026-12-22T09:00:00Z' });
});

export const platformFeedbackStatusInvalidTransitionHandler = http.put(STATUS, () => failure(409, 'PLATFORM_FEEDBACK_STATUS_TRANSITION_INVALID'));

export const platformFeedbackNoteHandler = http.post(NOTES, async ({ request }) => {
  const { body = 'Nota' } = await request.json().catch(() => ({}));
  return HttpResponse.json(platformFeedbackNote({ body }), { status: 201 });
});

export const platformFeedbackAttachmentHandler = http.get(ATTACHMENT, () => new HttpResponse(PNG_BYTES, { headers: { 'Content-Type': 'image/png' } }));

export const platformFeedbackExportHandler = (truncated = false) =>
  http.get(EXPORT, () =>
    new HttpResponse('﻿id,titulo\r\n', {
      headers: { 'Content-Type': 'text/csv', 'Content-Disposition': 'attachment; filename="feedback.csv"', ...(truncated ? { 'X-Export-Truncated': 'true' } : {}) },
    }),
  );

export const platformFeedbackHandlers = [
  platformFeedbackListHandler(),
  platformFeedbackExportHandler(),
  platformFeedbackDetailHandler(),
  platformFeedbackStatusHandler,
  platformFeedbackNoteHandler,
  platformFeedbackAttachmentHandler,
];
