import { milliseconds, percentOf, percentOrNoData, valueOrNoData } from '@/features/platform/lib/lastReportView';
import { backupText, ofTotal } from '@/features/platform/lib/lastReportItems';

const NO_CURRENT_DATA_STATES = ['OFFLINE', 'NEVER'];

const AREA_VERDICTS = {
  OK: { tone: 'success', label: 'Bien' },
  WARNING: { tone: 'warning', label: 'Atención' },
  CRITICAL: { tone: 'danger', label: 'Crítico' },
};

const OPEN_STATES = ['WARNING', 'CRITICAL'];

export function areaVerdict(healthState, area) {
  if (NO_CURRENT_DATA_STATES.includes(healthState)) return { tone: 'neutral', label: 'Sin dato actual' };
  return AREA_VERDICTS[area?.state] ?? null;
}

export function opensReasons(area) {
  return OPEN_STATES.includes(area?.state);
}

export function areaOf(areas, healthArea) {
  return areas.find((area) => area.area === healthArea);
}

export function needsAttention(areas, ...healthAreaNames) {
  return healthAreaNames.some((name) => opensReasons(areaOf(areas, name)));
}

function freeShare(free, total) {
  return percentOrNoData(percentOf(free, total));
}

export function healthAreas(report) {
  const { host, database, http } = report;
  return [
    { id: 'server', healthArea: 'HOST', title: 'Servidor', headline: `CPU ${percentOrNoData(host.cpuPercent)}`, detail: `Disco libre ${freeShare(host.diskFreeBytes, host.diskTotalBytes)}` },
    { id: 'database', healthArea: 'DATABASE', title: 'Base de datos', headline: `Pool ${ofTotal(database.poolActive, database.poolMax)}`, detail: `Conexiones ${ofTotal(database.connections, database.maxConnections)}` },
    { id: 'application', healthArea: 'APPLICATION', title: 'Aplicación', headline: `p95 ${milliseconds(http.p95Ms)}`, detail: `Errores 5xx ${valueOrNoData(http.status5xx)}` },
    { id: 'backup', healthArea: 'BACKUP', title: 'Backup', headline: backupText(database.backup), detail: null },
  ];
}
