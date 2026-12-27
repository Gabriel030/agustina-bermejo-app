import { formatBytes } from '@/features/backups';
import { formatDateTime } from '@/lib/billing';
import { formatDecimal } from '@/lib/formatNumber';
import { NO_DATA, formatUptime, milliseconds, percentOf, percentOrNoData, secondsOrNoData, valueOrNoData } from './lastReportView';

function bytesWithShare(part, total) {
  if (part == null || total == null) return NO_DATA;
  const share = percentOf(part, total);
  return `${formatBytes(part)} de ${formatBytes(total)} (${percentOrNoData(share)})`;
}

export function ofTotal(value, total) {
  if (value == null) return NO_DATA;
  return total == null ? formatDecimal(value) : `${formatDecimal(value)} de ${formatDecimal(total)}`;
}

export function backupText(backup) {
  if (!backup?.lastSuccessAt) return backup?.lastRunOk === false ? 'Sin backup exitoso; el último intento falló' : NO_DATA;
  const moment = formatDateTime(backup.lastSuccessAt);
  return backup.lastRunOk === false ? `${moment} (el último intento falló)` : moment;
}

export function serverItems(host) {
  return [
    { label: 'CPU del equipo', value: percentOrNoData(host.cpuPercent) },
    { label: 'Carga (1 min)', value: valueOrNoData(host.load1) },
    { label: 'Memoria libre', value: bytesWithShare(host.memAvailableBytes, host.memTotalBytes) },
    { label: 'Disco libre', value: bytesWithShare(host.diskFreeBytes, host.diskTotalBytes) },
    { label: 'Encendido hace', value: formatUptime(host.uptimeSeconds) },
  ];
}

export function databaseItems(database) {
  return [
    { label: 'Pool en uso', value: ofTotal(database.poolActive, database.poolMax) },
    { label: 'Pool en espera', value: valueOrNoData(database.poolPending) },
    { label: 'Conexiones', value: ofTotal(database.connections, database.maxConnections) },
    { label: 'Tamaño', value: valueOrNoData(database.sizeBytes, formatBytes) },
    { label: 'Consulta más larga', value: database.longestQueryMs == null ? NO_DATA : `${formatDecimal(database.longestQueryMs)} ms` },
    { label: 'Último backup', value: backupText(database.backup) },
    { label: 'Última migración', value: valueOrNoData(database.lastMigration, (version) => `V${version}`) },
  ];
}

export function applicationItems(jvm, app) {
  return [
    { label: 'Memoria heap', value: bytesWithShare(jvm.heapUsedBytes, jvm.heapMaxBytes) },
    { label: 'CPU de la app', value: percentOrNoData(jvm.processCpuPercent) },
    { label: 'App encendida hace', value: formatUptime(jvm.uptimeSeconds) },
    { label: 'Evento más viejo', value: secondsOrNoData(app.outboxOldestSeconds) },
    { label: 'Dead letters', value: valueOrNoData(app.deadLetters) },
    { label: 'Jobs atrasados', value: valueOrNoData(app.jobsStale) },
    { label: 'Jobs críticos', value: valueOrNoData(app.jobsStaleCritical) },
    { label: 'Jobs fallando', value: valueOrNoData(app.jobsFailing) },
    { label: 'Circuitos abiertos', value: valueOrNoData(app.circuitsOpen) },
  ];
}

export function httpItems(http) {
  return [
    { label: 'Pedidos', value: valueOrNoData(http.total) },
    { label: 'Correctos (2xx)', value: valueOrNoData(http.status2xx) },
    { label: 'Redirecciones (3xx)', value: valueOrNoData(http.status3xx) },
    { label: 'Errores 4xx', value: valueOrNoData(http.status4xx) },
    { label: 'Errores 5xx', value: valueOrNoData(http.status5xx) },
    { label: 'Latencia p50', value: milliseconds(http.p50Ms) },
    { label: 'Latencia p95', value: milliseconds(http.p95Ms) },
    { label: 'Latencia p99', value: milliseconds(http.p99Ms) },
  ];
}

export function lastHourItems(lastHour) {
  return [
    { label: 'Desde', value: formatDateTime(lastHour.from) },
    { label: 'Hasta', value: formatDateTime(lastHour.to) },
    { label: 'Muestras', value: valueOrNoData(lastHour.samples) },
    { label: 'Pedidos', value: valueOrNoData(lastHour.requestsTotal) },
    { label: 'Errores 4xx', value: valueOrNoData(lastHour.requests4xx) },
    { label: 'Errores 5xx', value: valueOrNoData(lastHour.requests5xx) },
    { label: 'CPU máxima del equipo', value: percentOrNoData(lastHour.maxHostCpuPercent) },
    { label: 'Heap máximo', value: percentOrNoData(lastHour.maxHeapUsedPercent) },
  ];
}
