import { milliseconds, percentOf, percentOrNoData, valueOrNoData } from '@/features/platform/lib/lastReportView';
import { backupText, ofTotal } from '@/features/platform/lib/lastReportItems';

const NO_CURRENT_DATA_STATES = ['OFFLINE', 'NEVER'];

export function areaVerdict(state) {
  if (state === 'OK') return { tone: 'success', label: 'Bien' };
  if (NO_CURRENT_DATA_STATES.includes(state)) return { tone: 'neutral', label: 'Sin dato actual' };
  return null;
}

function freeShare(free, total) {
  return percentOrNoData(percentOf(free, total));
}

export function healthAreas(report) {
  const { host, database, http } = report;
  return [
    { id: 'server', title: 'Servidor', headline: `CPU ${percentOrNoData(host.cpuPercent)}`, detail: `Disco libre ${freeShare(host.diskFreeBytes, host.diskTotalBytes)}` },
    { id: 'database', title: 'Base de datos', headline: `Pool ${ofTotal(database.poolActive, database.poolMax)}`, detail: `Conexiones ${ofTotal(database.connections, database.maxConnections)}` },
    { id: 'application', title: 'Aplicación', headline: `p95 ${milliseconds(http.p95Ms)}`, detail: `Errores 5xx ${valueOrNoData(http.status5xx)}` },
    { id: 'backup', title: 'Backup', headline: backupText(database.backup), detail: null },
  ];
}
