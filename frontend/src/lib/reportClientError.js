import { rememberClientError } from './monitoring/recentClientErrors';

let reporter = (payload) => console.error('client_error', payload);

export function setClientErrorReporter(next) {
  reporter = next;
}

export function reportClientError(error, context = {}) {
  try {
    rememberClientError(error, context);
    reporter({ name: error?.name, message: error?.message, stack: error?.stack, requestId: error?.requestId ?? null, status: error?.status ?? null, code: error?.code ?? null, ...context });
  } catch {
    return;
  }
}
