export function errorBody(code, { retryable = false, requestId = 'req-test-0001', violations = [], details } = {}) {
  return details === undefined ? { code, requestId, retryable, violations } : { code, requestId, retryable, violations, details };
}
