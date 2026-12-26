import { formatDecimal, formatPercent } from '@/lib/formatNumber';

export const NO_DATA = 'Sin dato';
export const NOT_MEASURED = 'Sin medir';

const FALLBACK_INTERVAL_SECONDS = 60;
const STALE_INTERVAL_MULTIPLIER = 3;

export function reportAgeSeconds(report, now = Date.now()) {
  const reference = report.receivedAt ?? report.sampledAt;
  return Math.max(0, Math.floor((now - new Date(reference).getTime()) / 1000));
}

export function isReportStale(report, now = Date.now()) {
  const interval = report.intervalSeconds ?? FALLBACK_INTERVAL_SECONDS;
  return reportAgeSeconds(report, now) > STALE_INTERVAL_MULTIPLIER * interval;
}

export function formatAge(seconds) {
  if (seconds < 60) return 'menos de 1 min';
  const minutes = Math.floor(seconds / 60);
  if (minutes < 60) return `${minutes} min`;
  const hours = Math.floor(minutes / 60);
  if (hours < 48) return `${hours} h`;
  return `${Math.floor(hours / 24)} d`;
}

export function formatUptime(seconds) {
  if (seconds == null) return NO_DATA;
  const days = Math.floor(seconds / 86400);
  const hours = Math.floor((seconds % 86400) / 3600);
  if (days > 0) return `${days} d ${hours} h`;
  const minutes = Math.floor((seconds % 3600) / 60);
  if (hours > 0) return `${hours} h ${minutes} min`;
  return `${minutes} min`;
}

export function percentOf(part, total) {
  if (part == null || !total) return null;
  return (part / total) * 100;
}

export function valueOrNoData(value, format = (raw) => formatDecimal(raw)) {
  return value == null ? NO_DATA : format(value);
}

export function percentOrNoData(value) {
  return value == null ? NO_DATA : formatPercent(value);
}

export function milliseconds(value) {
  return value == null ? NOT_MEASURED : `${formatDecimal(value)} ms`;
}

export function secondsOrNoData(value) {
  return value == null ? NO_DATA : `${formatDecimal(value)} s`;
}
