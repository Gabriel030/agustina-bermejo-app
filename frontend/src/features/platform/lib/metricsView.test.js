import { describe, expect, it } from 'vitest';
import {
  METRIC_CHARTS,
  METRIC_RANGES,
  chartRowsOf,
  hasChartValues,
  metricsWindowOf,
  pointLabel,
  rangeOf,
  routesCoverageText,
  stepText,
} from './metricsView';

const series = (metric, values, overrides = {}) => ({
  metric,
  unit: 'COUNT',
  from: '2026-12-27T10:00:00',
  to: '2026-12-27T10:15:00',
  stepSeconds: 300,
  summarizedByHour: true,
  points: values.map((value, index) => ({ at: `2026-12-27T10:${String(index * 5).padStart(2, '0')}:00`, value })),
  ...overrides,
});

const chart = (id) => METRIC_CHARTS.find((candidate) => candidate.id === id);

describe('metricsView', () => {
  it('rangesAreOneHourOneDaySevenDaysAndThirtyDaysWithAtMostThreeHundredPoints', () => {
    expect(METRIC_RANGES.map((range) => range.id)).toEqual(['1h', '24h', '7d', '30d']);
    METRIC_RANGES.forEach((range) => expect(range.seconds / range.stepSeconds).toBeLessThanOrEqual(300));
  });

  it('unknownRangeFallsBackToTwentyFourHours', () => {
    expect(rangeOf('nope').id).toBe('24h');
  });

  it('windowEndsAtTheNextWholeMinuteAndStartsOneRangeBefore', () => {
    const now = new Date(2026, 11, 27, 10, 7, 30).getTime();
    expect(metricsWindowOf(rangeOf('1h'), now)).toEqual({ from: '2026-12-27T09:08:00', to: '2026-12-27T10:08:00' });
  });

  it.each([
    [60, 'cada 1 min'],
    [300, 'cada 5 min'],
    [3600, 'cada 1 hora'],
    [14400, 'cada 4 horas'],
  ])('stepOf%sSecondsReadsAs%s', (seconds, text) => {
    expect(stepText(seconds)).toBe(text);
  });

  it('shortRangesLabelPointsWithTheTimeAndLongOnesWithTheDate', () => {
    expect(pointLabel('2026-12-27T10:05:00', '24h')).toBe('10:05');
    expect(pointLabel('2026-12-27T10:05:00', '7d')).toBe('27/12 10:05');
  });

  it('rowsMergeTheSeriesOfOneChartByInstantAndKeepGapsAsNull', () => {
    const rows = chartRowsOf(chart('cpuMemory'), { hostCpu: series('hostCpu', [10, null, 30]), hostMemory: series('hostMemory', [40, 50, null]) }, '24h');
    expect(rows).toEqual([
      { label: '10:00', hostCpu: 10, hostMemory: 40 },
      { label: '10:05', hostCpu: null, hostMemory: 50 },
      { label: '10:10', hostCpu: 30, hostMemory: null },
    ]);
  });

  it('databaseSizeIsShownInMegabytes', () => {
    const rows = chartRowsOf(chart('dbSize'), { dbSize: series('dbSize', [734003200, null, null], { unit: 'BYTES' }) }, '24h');
    expect(rows[0].dbSize).toBeCloseTo(700, 0);
  });

  it('aChartWithoutAnyValueHasNoRowsSoTheEmptyStateShows', () => {
    const rows = chartRowsOf(chart('latency'), { latencyP95: series('latencyP95', [null, null, null]) }, '24h');
    expect(rows).toEqual([]);
    expect(hasChartValues(rows)).toBe(false);
  });

  it('percentageChartsKeepTheAxisFromZeroToOneHundred', () => {
    expect(chart('cpuMemory').yDomain).toEqual([0, 100]);
    expect(chart('disk').yDomain).toEqual([0, 100]);
    expect(chart('heap').yDomain).toEqual([0, 100]);
    expect(chart('requests').yDomain).toBeUndefined();
  });

  it('latencyAndCpuMarkTheThresholdOfTheHealthRules', () => {
    expect(chart('latency').goal.value).toBe(2000);
    expect(chart('cpuMemory').goal.value).toBe(80);
  });

  it('clientErrorsAreLabelledAsInformative', () => {
    expect(chart('errors4xx').informative).toBe(true);
    expect(chart('errors5xx').informative).toBeFalsy();
  });

  it('routesCoverageExplainsWhenTheTableStartsLaterThanTheRange', () => {
    expect(routesCoverageText('2026-12-20T16:00:00', '2026-11-27T16:00:00')).toBe('Las rutas se guardan 7 días: la tabla cubre desde el 20/12 16:00.');
    expect(routesCoverageText('2026-11-27T16:00:00', '2026-11-27T16:00:00')).toBeNull();
  });
});
