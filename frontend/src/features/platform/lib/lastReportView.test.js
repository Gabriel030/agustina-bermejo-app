import { describe, expect, it } from 'vitest';
import { formatAge, formatUptime, milliseconds, percentOf, reportAgeSeconds } from './lastReportView';

const NOW = new Date('2026-12-25T12:00:00Z').getTime();
const report = (overrides = {}) => ({ sampledAt: '2026-12-25T11:59:00Z', receivedAt: '2026-12-25T11:59:10Z', intervalSeconds: 60, ...overrides });

describe('lastReportView', () => {
  it('ageIsMeasuredFromTheReceptionInstant', () => {
    expect(reportAgeSeconds(report(), NOW)).toBe(50);
  });

  it('ageFallsBackToTheSampleWhenReceptionIsMissing', () => {
    expect(reportAgeSeconds(report({ receivedAt: null }), NOW)).toBe(60);
  });

  it.each([
    [30, 'menos de 1 min'],
    [120, '2 min'],
    [7200, '2 h'],
    [259200, '3 d'],
  ])('formatsAgeOf%iSeconds', (seconds, expected) => {
    expect(formatAge(seconds)).toBe(expected);
  });

  it('formatsUptimeInDaysAndHours', () => {
    expect(formatUptime(93600)).toBe('1 d 2 h');
    expect(formatUptime(null)).toBe('Sin dato');
  });

  it('percentOfReturnsNullWithoutTotal', () => {
    expect(percentOf(5, 0)).toBeNull();
    expect(percentOf(null, 10)).toBeNull();
    expect(percentOf(5, 10)).toBe(50);
  });

  it('unmeasuredLatencyIsLabelled', () => {
    expect(milliseconds(null)).toBe('Sin medir');
    expect(milliseconds(1200)).toBe('1.200 ms');
  });
});
