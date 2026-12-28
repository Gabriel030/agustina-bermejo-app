const MINUTE_SECONDS = 60;
const HOUR_SECONDS = 3600;
const BYTES_PER_MEGABYTE = 1048576;
const BYTE_METRICS = ['dbSize'];

export const METRIC_RANGES = [
  { id: '1h', label: '1 hora', seconds: 3600, stepSeconds: 60 },
  { id: '24h', label: '24 horas', seconds: 86400, stepSeconds: 300 },
  { id: '7d', label: '7 días', seconds: 604800, stepSeconds: 3600 },
  { id: '30d', label: '30 días', seconds: 2592000, stepSeconds: 14400 },
];

export const DEFAULT_RANGE_ID = '24h';

export const METRIC_CHARTS = [
  {
    id: 'requests',
    title: 'Pedidos',
    subtitle: 'Pedidos recibidos en cada intervalo',
    kind: 'bar',
    series: [{ metric: 'requests', label: 'Pedidos', unit: 'count' }],
  },
  {
    id: 'errors5xx',
    title: 'Errores 5xx',
    subtitle: 'Fallas del servidor en cada intervalo',
    kind: 'bar',
    series: [{ metric: 'errors5xx', label: 'Errores 5xx', unit: 'count' }],
  },
  {
    id: 'errors4xx',
    title: 'Errores 4xx',
    subtitle: 'Pedidos rechazados por datos o permisos del cliente',
    kind: 'bar',
    informative: true,
    series: [{ metric: 'errors4xx', label: 'Errores 4xx', unit: 'count' }],
  },
  {
    id: 'latency',
    title: 'Latencia p95',
    subtitle: 'El 95 % de los pedidos tarda menos que esto',
    kind: 'line',
    goal: { value: 2000, label: 'Crítico: 2 s' },
    emptyDescription: 'La instancia todavía no mide la latencia o no reportó en este rango.',
    series: [{ metric: 'latencyP95', label: 'p95', unit: 'milliseconds' }],
  },
  {
    id: 'cpuMemory',
    title: 'Equipo: CPU y memoria',
    subtitle: 'Porcentaje de uso del servidor',
    kind: 'line',
    yDomain: [0, 100],
    goal: { value: 80, label: 'Atención: 80 %' },
    series: [
      { metric: 'hostCpu', label: 'CPU', unit: 'percent' },
      { metric: 'hostMemory', label: 'Memoria usada', unit: 'percent' },
    ],
  },
  {
    id: 'disk',
    title: 'Equipo: disco',
    subtitle: 'Porcentaje usado del disco de los datos',
    kind: 'line',
    yDomain: [0, 100],
    series: [{ metric: 'hostDisk', label: 'Disco usado', unit: 'percent' }],
  },
  {
    id: 'heap',
    title: 'Aplicación: memoria',
    subtitle: 'Porcentaje de la memoria asignada que usa la aplicación',
    kind: 'line',
    yDomain: [0, 100],
    series: [{ metric: 'heap', label: 'Memoria usada', unit: 'percent' }],
  },
  {
    id: 'connections',
    title: 'Base de datos: conexiones',
    subtitle: 'Conexiones en uso de la aplicación y abiertas en la base',
    kind: 'line',
    series: [
      { metric: 'pool', label: 'Conexiones de la aplicación', unit: 'count' },
      { metric: 'dbConnections', label: 'Conexiones de la base', unit: 'count' },
    ],
  },
  {
    id: 'dbSize',
    title: 'Base de datos: tamaño',
    subtitle: 'Espacio que ocupa la base',
    kind: 'line',
    series: [{ metric: 'dbSize', label: 'Tamaño', unit: 'megabytes' }],
  },
];

export function rangeOf(rangeId) {
  return METRIC_RANGES.find((range) => range.id === rangeId) ?? METRIC_RANGES.find((range) => range.id === DEFAULT_RANGE_ID);
}

const twoDigits = (value) => String(value).padStart(2, '0');

function localIso(date) {
  const day = `${date.getFullYear()}-${twoDigits(date.getMonth() + 1)}-${twoDigits(date.getDate())}`;
  const time = `${twoDigits(date.getHours())}:${twoDigits(date.getMinutes())}:${twoDigits(date.getSeconds())}`;
  return `${day}T${time}`;
}

export function metricsWindowOf(range, now = Date.now()) {
  const toMillis = Math.ceil(now / (MINUTE_SECONDS * 1000)) * MINUTE_SECONDS * 1000;
  const fromMillis = toMillis - range.seconds * 1000;
  return { from: localIso(new Date(fromMillis)), to: localIso(new Date(toMillis)) };
}

export function stepText(stepSeconds) {
  if (stepSeconds < HOUR_SECONDS) return `cada ${stepSeconds / MINUTE_SECONDS} min`;
  const hours = stepSeconds / HOUR_SECONDS;
  return `cada ${hours} ${hours === 1 ? 'hora' : 'horas'}`;
}

export function pointLabel(at, rangeId) {
  const [date, time] = at.split('T');
  const hourAndMinute = time.slice(0, 5);
  if (rangeId === '1h' || rangeId === '24h') return hourAndMinute;
  const [, month, day] = date.split('-');
  return `${day}/${month} ${hourAndMinute}`;
}

function valueOf(point, metric) {
  if (point.value == null) return null;
  const value = Number(point.value);
  return BYTE_METRICS.includes(metric) ? value / BYTES_PER_MEGABYTE : value;
}

export function chartRowsOf(chart, seriesByMetric, rangeId) {
  const first = seriesByMetric[chart.series[0].metric];
  if (!first) return [];
  const rows = first.points.map((point, index) => {
    const row = { label: pointLabel(point.at, rangeId) };
    chart.series.forEach(({ metric }) => {
      const sibling = seriesByMetric[metric]?.points[index];
      row[metric] = sibling ? valueOf(sibling, metric) : null;
    });
    return row;
  });
  return hasChartValues(rows) ? rows : [];
}

export function hasChartValues(rows) {
  return rows.some((row) => Object.entries(row).some(([key, value]) => key !== 'label' && value != null));
}

export function routesCoverageText(coveredFrom, requestedFrom) {
  if (coveredFrom <= requestedFrom) return null;
  const [date, time] = coveredFrom.split('T');
  const [, month, day] = date.split('-');
  return `Las rutas se guardan 7 días: la tabla cubre desde el ${day}/${month} ${time.slice(0, 5)}.`;
}
