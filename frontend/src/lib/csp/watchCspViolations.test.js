import { afterEach, describe, expect, it, vi } from 'vitest';
import { setClientErrorReporter } from '@/lib/reportClientError';
import { watchCspViolations } from './watchCspViolations';

function violationEvent(effectiveDirective) {
  const event = new Event('securitypolicyviolation');
  Object.assign(event, { effectiveDirective, disposition: 'report', blockedURI: 'inline', sourceFile: 'https://app/assets/index.js', lineNumber: 7 });
  return event;
}

describe('watchCspViolations', () => {
  afterEach(() => setClientErrorReporter((payload) => console.error('client_error', payload)));

  it('givenAStyleViolation_whenItFires_thenItIsReportedWithItsDirectiveAndSource', () => {
    const reporter = vi.fn();
    setClientErrorReporter(reporter);
    const stop = watchCspViolations(document);

    document.dispatchEvent(violationEvent('style-src-elem'));
    stop();

    expect(reporter).toHaveBeenCalledTimes(1);
    expect(reporter.mock.calls[0][0]).toMatchObject({
      scope: 'csp-violation',
      message: 'csp-style-violation:style-src-elem',
      effectiveDirective: 'style-src-elem',
      disposition: 'report',
      blockedUri: 'inline',
      lineNumber: 7,
    });
  });

  it('givenTheSameStyleViolationTwice_whenItFires_thenItIsReportedOnce', () => {
    const reporter = vi.fn();
    setClientErrorReporter(reporter);
    const stop = watchCspViolations(document);

    document.dispatchEvent(violationEvent('style-src-elem'));
    document.dispatchEvent(violationEvent('style-src-elem'));
    stop();

    expect(reporter).toHaveBeenCalledTimes(1);
  });

  it('givenAScriptViolation_whenItFires_thenItIsNotReported', () => {
    const reporter = vi.fn();
    setClientErrorReporter(reporter);
    const stop = watchCspViolations(document);

    document.dispatchEvent(violationEvent('script-src-elem'));
    stop();

    expect(reporter).not.toHaveBeenCalled();
  });

  it('givenTheWatcherWasStopped_whenAStyleViolationFires_thenNothingIsReported', () => {
    const reporter = vi.fn();
    setClientErrorReporter(reporter);
    const stop = watchCspViolations(document);
    stop();

    document.dispatchEvent(violationEvent('style-src'));

    expect(reporter).not.toHaveBeenCalled();
  });
});
