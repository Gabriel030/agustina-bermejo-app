import { snapshotRecentErrors } from '@/lib/monitoring/recentClientErrors';

const FEEDBACK_TITLE_MIN_LENGTH = 3;
const FEEDBACK_DETAIL_MIN_LENGTH = 10;

const TITLE_ERROR = 'Escribí un título de al menos 3 letras.';
const DETAIL_ERROR = 'Contanos un poco más: al menos 10 letras.';

export function validateFeedbackText({ title, detail }) {
  const errors = {};
  if (title.trim().length < FEEDBACK_TITLE_MIN_LENGTH) errors.title = TITLE_ERROR;
  if (detail.trim().length < FEEDBACK_DETAIL_MIN_LENGTH) errors.detail = DETAIL_ERROR;
  return errors;
}

export function fieldErrorsFromSubmitError(error) {
  if (error?.code !== 'FEEDBACK_INVALID') return {};
  const invalidFields = (error.violations ?? []).map((violation) => violation.field);
  const errors = {};
  if (invalidFields.includes('title')) errors.title = TITLE_ERROR;
  if (invalidFields.includes('detail')) errors.detail = DETAIL_ERROR;
  return errors;
}

function browserLabel({ family, majorVersion }) {
  return majorVersion ? `${family} ${majorVersion}` : family;
}

function clientContextPayload(context, appVersion) {
  return {
    appVersion,
    browser: browserLabel(context.browser),
    dpr: Math.round(context.devicePixelRatio),
    online: context.online,
    pwa: context.pwa,
    theme: context.theme,
    viewport: `${context.viewport.width}x${context.viewport.height}`,
  };
}

function screenFieldsOf({ aboutScreen, screen }) {
  return aboutScreen ? { screenPattern: screen.pattern, screenName: screen.name } : {};
}

export function buildFeedbackMeta({ title, detail, activeRole, aboutScreen, screen, context, appVersion }) {
  return {
    title: title.trim(),
    detail: detail.trim(),
    activeRole,
    aboutScreen,
    ...screenFieldsOf({ aboutScreen, screen }),
    clientContext: clientContextPayload(context, appVersion),
    recentErrors: snapshotRecentErrors(),
  };
}

export function buildFeedbackFormData(meta, imageFiles) {
  const form = new FormData();
  form.append('meta', new Blob([JSON.stringify(meta)], { type: 'application/json' }));
  imageFiles.forEach((imageFile) => form.append('images', imageFile));
  return form;
}
