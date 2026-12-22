import { reportClientError } from '@/lib/reportClientError';

const STYLE_DIRECTIVES = ['style-src', 'style-src-elem', 'style-src-attr'];

export function describeViolation(event) {
  return {
    disposition: event.disposition,
    effectiveDirective: event.effectiveDirective,
    blockedUri: event.blockedURI,
    sourceFile: event.sourceFile,
    lineNumber: event.lineNumber,
    pathname: globalThis.location?.pathname,
  };
}

export function isStyleViolation(event) {
  return STYLE_DIRECTIVES.includes(event.effectiveDirective);
}

function violationKey(event) {
  return [event.effectiveDirective, event.blockedURI, event.sourceFile, event.lineNumber].join('|');
}

export function watchCspViolations(target = document) {
  const alreadyReported = new Set();
  const handler = (event) => {
    if (!isStyleViolation(event)) return;
    const key = violationKey(event);
    if (alreadyReported.has(key)) return;
    alreadyReported.add(key);
    reportClientError(new Error(`csp-style-violation:${event.effectiveDirective}`), { scope: 'csp-violation', ...describeViolation(event) });
  };
  target.addEventListener('securitypolicyviolation', handler);
  return () => target.removeEventListener('securitypolicyviolation', handler);
}
