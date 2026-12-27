export const reportedAt = (offsetSeconds = 30) => new Date(Date.now() - offsetSeconds * 1000).toISOString();

export const platformInstanceReport = (overrides = {}) => ({
  sampledAt: reportedAt(40),
  receivedAt: reportedAt(30),
  intervalSeconds: 60,
  windowSeconds: 60,
  partial: false,
  appVersion: '1.42.0',
  host: {
    cpuPercent: 23.4,
    load1: 0.52,
    memTotalBytes: 17179869184,
    memAvailableBytes: 9663676416,
    diskTotalBytes: 512110190592,
    diskFreeBytes: 322629420933,
    uptimeSeconds: 1209600,
  },
  jvm: { heapUsedBytes: 402653184, heapMaxBytes: 805306368, processCpuPercent: 4.2, uptimeSeconds: 518400 },
  http: {
    total: 410,
    status2xx: 380,
    status3xx: 10,
    status4xx: 18,
    status5xx: 2,
    p50Ms: null,
    p95Ms: null,
    p99Ms: null,
    topRoutes: [
      { method: 'GET', route: '/me/calendar', count: 120, errors4xx: 0, errors5xx: 0, p95Ms: null },
      { method: 'POST', route: '/payments', count: 30, errors4xx: 4, errors5xx: 2, p95Ms: null },
    ],
    topErrorCodes: [],
  },
  database: {
    poolActive: 3,
    poolMax: 20,
    poolPending: 0,
    sizeBytes: 734003200,
    connections: 9,
    maxConnections: 100,
    longestQueryMs: 120,
    backup: { lastSuccessAt: '2026-12-25T06:00:00Z', lastRunOk: true },
    lastMigration: 635,
  },
  app: { outboxOldestSeconds: 0, deadLetters: 0, jobsStale: 0, jobsStaleCritical: 0, jobsFailing: 0, circuitsOpen: 0 },
  ...overrides,
});

export const platformInstanceLastHour = (overrides = {}) => ({
  from: '2026-12-25T11:00:00Z',
  to: '2026-12-25T12:00:00Z',
  samples: 58,
  requestsTotal: 24500,
  requests4xx: 1100,
  requests5xx: 12,
  maxHostCpuPercent: 71.5,
  maxHeapUsedPercent: 63.2,
  ...overrides,
});

export const platformInstanceLastReport = (overrides = {}) => ({
  report: platformInstanceReport(),
  lastHour: platformInstanceLastHour(),
  ...overrides,
});

export const platformInstanceHealth = (overrides = {}) => ({
  state: 'OK',
  since: '2026-12-24T09:00:00Z',
  evaluatedAt: reportedAt(20),
  reasons: [],
  lastReport: platformInstanceLastReport(),
  recentEvents: [
    { fromState: 'WARNING', toState: 'OK', at: '2026-12-24T09:00:00Z', reasons: [] },
    { fromState: 'OK', toState: 'WARNING', at: '2026-12-23T18:30:00Z', reasons: ['Disco libre 21 % (amarillo < 25 %)'] },
    { fromState: null, toState: 'OK', at: '2026-12-20T08:00:00Z', reasons: [] },
  ],
  availability7dPercent: 99.5,
  availability30dPercent: 98.25,
  ...overrides,
});

export const platformOverview = (overrides = {}) => ({
  environment: 'PROD',
  total: 5,
  counts: { OK: 2, WARNING: 1, CRITICAL: 0, STALE: 0, OFFLINE: 1, NEVER: 1 },
  attention: [
    {
      instituteId: 3,
      name: 'Instituto Sur',
      environment: 'PROD',
      hostLabel: 'pc-servidor',
      health: { state: 'WARNING', since: '2026-12-25T10:00:00Z', reasons: ['Disco libre 21 % (amarillo < 25 %)', 'p95 1,3 s (amarillo > 1 s)'] },
      lastReportAt: reportedAt(55),
    },
    {
      instituteId: 2,
      name: 'Instituto Norte',
      environment: 'PROD',
      hostLabel: null,
      health: { state: 'OFFLINE', since: '2026-12-25T09:00:00Z', reasons: ['Sin reporte hace 42 min (umbral: 15 min)'] },
      lastReportAt: reportedAt(2520),
    },
  ],
  ...overrides,
});

export const instituteHealthStatus = (state = 'OK', reasons = []) => ({ state, since: '2026-12-25T10:00:00Z', reasons });
