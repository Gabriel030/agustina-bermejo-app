import { moneyValue } from '@/lib/utils';
import { formatShortMonth } from '../dashboardMetrics';

const PERCENT_SCALE = 100;

export const HISTORY_SERIES = [
  { key: 'expected', label: 'Proyectado (foto del mes anterior)', unit: 'money', color: 'var(--accent)', pattern: 'hatch' },
  { key: 'collected', label: 'Cobrado', unit: 'money', color: 'var(--accent)' },
];

function deviationPercent(deviation) {
  const expected = moneyValue(deviation.expected);
  return expected === 0 ? null : (moneyValue(deviation.difference) / expected) * PERCENT_SCALE;
}

export function historyRowsOf(snapshots) {
  return snapshots
    .filter((snapshot) => snapshot.deviation)
    .map((snapshot) => ({
      id: snapshot.id,
      label: formatShortMonth(snapshot.cutoffDate.slice(0, 7)),
      monthLabel: formatShortMonth(snapshot.cutoffDate.slice(0, 7)),
      closedMonths: snapshot.deviation.closedMonths,
      expected: snapshot.deviation.expected,
      collected: snapshot.deviation.collected,
      difference: snapshot.deviation.difference,
      percent: deviationPercent(snapshot.deviation),
    }))
    .reverse();
}

export function meanAbsoluteDeviation(rows) {
  const percents = rows.map((row) => row.percent).filter((percent) => percent !== null);
  if (percents.length === 0) return null;
  return percents.reduce((sum, percent) => sum + Math.abs(percent), 0) / percents.length;
}
