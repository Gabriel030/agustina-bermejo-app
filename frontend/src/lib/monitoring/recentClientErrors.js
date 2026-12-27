import { maskSensitiveText } from './maskSensitiveText';
import { keepKnownMessage, keepKnownScope, keepRequestId } from './scrubClientEvent';

const RECENT_ERRORS_CAPACITY = 5;

function messageOf(error) {
  if (typeof error?.message !== 'string') return null;
  return maskSensitiveText(keepKnownMessage(error.message));
}

function textOrNull(value) {
  return typeof value === 'string' ? value : null;
}

function toRecentEntry(error, context) {
  return {
    at: new Date().toISOString(),
    scope: keepKnownScope(context?.scope) ?? null,
    name: textOrNull(error?.name),
    message: messageOf(error),
    status: Number.isInteger(error?.status) ? error.status : null,
    code: textOrNull(error?.code),
    requestId: keepRequestId(error?.requestId) ?? null,
  };
}

export function createRecentClientErrorBuffer(capacity) {
  let entries = [];
  return {
    remember(error, context) {
      entries = [...entries, toRecentEntry(error, context)].slice(-capacity);
    },
    snapshot() {
      return [...entries];
    },
  };
}

const recentClientErrors = createRecentClientErrorBuffer(RECENT_ERRORS_CAPACITY);

export function rememberClientError(error, context) {
  recentClientErrors.remember(error, context);
}

export function snapshotRecentErrors() {
  return recentClientErrors.snapshot();
}
