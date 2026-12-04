import { describe, expect, it } from 'vitest';
import {
  isFutureSchedule,
  partitionSessions,
  toDateField,
  toInstant,
  toScheduledAt,
  toTimeField,
} from '@/features/informative-sessions/lib/sessionSchedule';

const NOW = new Date('2026-12-04T15:00:00Z').getTime();

describe('sessionSchedule', () => {
  it('readsAnOffsetlessTimestampAsArgentinaWallClock', () => {
    expect(toInstant('2026-12-18T19:00:00').toISOString()).toBe('2026-12-18T22:00:00.000Z');
    expect(toInstant('2026-12-18T22:00:00Z').toISOString()).toBe('2026-12-18T22:00:00.000Z');
  });

  it('splitsATimestampIntoTheDateAndTwentyFourHourFields', () => {
    expect(toDateField('2026-12-18T22:00:00Z')).toBe('2026-12-18');
    expect(toTimeField('2026-12-18T22:00:00Z')).toBe('19:00');
    expect(toTimeField('2026-12-18T00:30:00')).toBe('00:30');
  });

  it('buildsTheOffsetlessTimestampTheBackendExpects', () => {
    expect(toScheduledAt('2026-12-18', '19:00')).toBe('2026-12-18T19:00:00');
  });

  it('treatsOnlyLaterInstantsAsFuture', () => {
    expect(isFutureSchedule('2026-12-04', '12:01', NOW)).toBe(true);
    expect(isFutureSchedule('2026-12-04', '12:00', NOW)).toBe(false);
    expect(isFutureSchedule('2026-12-03', '23:59', NOW)).toBe(false);
  });

  it('putsPastScheduledSessionsInPastAndOrdersEachBucket', () => {
    const scheduled = [
      { id: 1, scheduledAt: '2026-12-20T10:00:00' },
      { id: 2, scheduledAt: '2026-11-01T10:00:00' },
      { id: 3, scheduledAt: '2026-12-10T10:00:00' },
      { id: 4, scheduledAt: '2026-10-01T10:00:00' },
    ];
    const cancelled = [
      { id: 6, scheduledAt: '2026-12-15T10:00:00' },
      { id: 5, scheduledAt: '2026-12-09T10:00:00' },
    ];

    const buckets = partitionSessions(scheduled, cancelled, NOW);

    expect(buckets.upcoming.map((session) => session.id)).toEqual([3, 1]);
    expect(buckets.past.map((session) => session.id)).toEqual([2, 4]);
    expect(buckets.cancelled.map((session) => session.id)).toEqual([5, 6]);
  });

  it('returnsEmptyBucketsWhileThereIsNoData', () => {
    expect(partitionSessions(undefined, undefined, NOW)).toEqual({ upcoming: [], past: [], cancelled: [] });
  });
});
