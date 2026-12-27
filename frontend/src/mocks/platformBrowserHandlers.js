import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';

const INSTITUTES = [
  {
    id: 1,
    name: 'Instituto San Martín',
    webAddress: 'https://sanmartin.example.org',
    environment: 'PROD',
    hostLabel: 'pc-servidor',
    appVersion: '1.42.0',
    lastSeenAt: '2026-12-18T10:02:00',
    connectionState: 'CONNECTED',
    health: { state: 'OK', since: '2026-12-18T09:00:00', reasons: [] },
    lastReportAt: '2026-12-18T10:02:00',
    modules: [
      { code: 'BILLING', enabled: true, mode: 'FULL', version: 3 },
      { code: 'PAYMENT_METHOD_GATEWAY', enabled: true, mode: 'OFF', version: 1 },
    ],
    pendingChanges: [],
  },
  {
    id: 2,
    name: 'Instituto Belgrano',
    webAddress: 'https://belgrano.example.org',
    environment: 'PROD',
    hostLabel: 'pc-servidor',
    appVersion: '1.42.0',
    lastSeenAt: '2026-12-18T10:00:00',
    connectionState: 'CONNECTED',
    health: { state: 'WARNING', since: '2026-12-18T09:30:00', reasons: ['Disco libre 21 % (amarillo < 25 %)', 'p95 1,3 s (amarillo > 1 s)'] },
    lastReportAt: '2026-12-18T10:02:00',
    modules: [
      { code: 'BILLING', enabled: true, mode: 'FULL', version: 3 },
      { code: 'ANALYTICS', enabled: false, mode: 'OFF', version: 1 },
    ],
    pendingChanges: [{ changeId: 11, code: 'ANALYTICS', enabled: true, requestedAt: '2026-12-18T10:02:00' }],
  },
  {
    id: 3,
    name: 'Instituto Rivadavia',
    webAddress: 'https://rivadavia.example.org',
    environment: 'PROD',
    hostLabel: null,
    appVersion: '1.41.2',
    lastSeenAt: '2026-12-18T09:12:00',
    connectionState: 'OFFLINE',
    health: { state: 'OFFLINE', since: '2026-12-18T09:00:00', reasons: ['Sin reporte hace 42 min (umbral: 15 min)'] },
    lastReportAt: '2026-12-18T10:02:00',
    modules: [{ code: 'BILLING', enabled: true, mode: 'MIRROR', version: 2 }],
    pendingChanges: [],
  },
  {
    id: 4,
    name: 'Instituto San Martín',
    webAddress: 'http://100.120.176.45:8081',
    environment: 'DEV',
    hostLabel: 'pc-servidor',
    appVersion: '1.43.0-SNAPSHOT',
    lastSeenAt: '2026-12-18T10:05:00',
    connectionState: 'CONNECTED',
    health: { state: 'OK', since: '2026-12-18T09:00:00', reasons: [] },
    lastReportAt: '2026-12-18T10:02:00',
    modules: [{ code: 'BILLING', enabled: true, mode: 'FULL', version: 3 }],
    pendingChanges: [],
  },
];

function overviewOf(environment) {
  const institutes = INSTITUTES.filter((institute) => institute.environment === environment);
  const counts = { OK: 0, WARNING: 0, CRITICAL: 0, STALE: 0, OFFLINE: 0, NEVER: 0 };
  institutes.forEach((institute) => {
    counts[institute.health.state] += 1;
  });
  const attention = institutes
    .filter((institute) => !['OK', 'NEVER'].includes(institute.health.state))
    .map((institute) => ({ instituteId: institute.id, name: institute.name, environment: institute.environment, hostLabel: institute.hostLabel, health: institute.health, lastReportAt: institute.lastReportAt }));
  return { environment, total: institutes.length, counts, attention };
}

function healthOf(id) {
  const institute = INSTITUTES.find((item) => item.id === id);
  return {
    state: institute.health.state,
    since: institute.health.since,
    evaluatedAt: '2026-12-18T10:03:00',
    reasons: institute.health.reasons,
    lastReport: { report: null, lastHour: null },
    recentEvents: [{ fromState: null, toState: institute.health.state, at: institute.health.since, reasons: institute.health.reasons }],
    availability7dPercent: 99.2,
    availability30dPercent: 98.7,
  };
}

const CHANGES = {
  content: [
    {
      id: 11,
      code: 'ANALYTICS',
      enabled: true,
      reason: 'Pedido del instituto',
      requestedBy: { id: 105, fullName: 'Pablo Plataforma' },
      requestedAt: '2026-12-18T10:02:00',
      status: 'PENDING',
    },
  ],
  totalElements: 1,
  totalPages: 1,
  number: 0,
  size: 10,
  numberOfElements: 1,
  first: true,
  last: true,
  empty: false,
};

const RECOVERY_CODES = ['AAAAA-BBBBB', 'CCCCC-DDDDD', 'EEEEE-FFFFF', 'GGGGG-HHHHH', 'JJJJJ-KKKKK', 'LLLLL-MMMMM', 'NNNNN-PPPPP', 'QQQQQ-RRRRR', 'SSSSS-TTTTT', 'UUUUU-VVVVV'];

const DEAD_LETTERS = [
  {
    publicationId: '3f1c2a52-6d1e-4c63-9a34-5b0d9a7e1f10',
    listenerId: 'com.red_escuela.backend.notification.SomeListener.handle(java.lang.Object)',
    eventType: 'com.red_escuela.backend.billing.events.InvoiceIssuedEvent',
    attempts: 100,
    publicationDate: '2026-12-17T10:00:00Z',
    deadLetteredAt: '2026-12-18T10:00:00Z',
  },
];

export function platformBrowserHandlers() {
  return [
    http.get(`${API}/me/mfa`, () =>
      HttpResponse.json({ available: true, required: false, enabled: false, remainingRecoveryCodes: 0, totalRecoveryCodes: 0 }),
    ),
    http.post(`${API}/me/mfa/enrollment/start`, () =>
      HttpResponse.json({ secret: 'JBSWY3DPEHPK3PXP', provisioningUri: 'otpauth://totp/Instituto:demo?secret=JBSWY3DPEHPK3PXP&issuer=Instituto' }),
    ),
    http.post(`${API}/me/mfa/enrollment/confirm`, () => HttpResponse.json({ recoveryCodes: RECOVERY_CODES })),
    http.post(`${API}/me/mfa/disable`, () => new HttpResponse(null, { status: 204 })),
    http.post(`${API}/me/mfa/recovery-codes/regenerate`, () => HttpResponse.json({ recoveryCodes: RECOVERY_CODES })),
    http.get(`${API}/platform/institutes`, ({ request }) => {
      const environment = new URL(request.url).searchParams.get('environment');
      return HttpResponse.json(environment ? INSTITUTES.filter((institute) => institute.environment === environment) : INSTITUTES);
    }),
http.get(`${API}/platform/overview`, ({ request }) => HttpResponse.json(overviewOf(new URL(request.url).searchParams.get('environment') ?? 'PROD'))),
http.get(`${API}/platform/institutes/:id/health`, ({ params }) => HttpResponse.json(healthOf(Number(params.id)))),
http.get(`${API}/platform/institutes/:id/feature-changes`, () => HttpResponse.json(CHANGES)),
    http.put(`${API}/platform/institutes/:id/features/:code`, () => HttpResponse.json(CHANGES.content[0], { status: 202 })),
    http.post(`${API}/platform/institutes/:id/credential/regeneration`, ({ params }) =>
      HttpResponse.json({ instituteId: Number(params.id), credential: 'ic_credencial_regenerada_de_demostracion' }, { status: 201 }),
    ),
    http.get(`${API}/platform/event-dead-letters`, () => HttpResponse.json(DEAD_LETTERS)),
    http.post(`${API}/platform/event-dead-letters/:id/replay`, ({ params }) =>
      HttpResponse.json(DEAD_LETTERS.find((entry) => entry.publicationId === params.id) ?? DEAD_LETTERS[0]),
    ),
    http.post(`${API}/platform/institutes`, async ({ request }) => {
      const body = await request.json();
      return HttpResponse.json(
        { institute: { ...INSTITUTES[0], id: 5, name: body.name, webAddress: body.webAddress, environment: body.environment ?? 'PROD', hostLabel: body.hostLabel ?? null, modules: [], pendingChanges: [], connectionState: 'NEVER_CONNECTED', health: { state: 'NEVER', since: '2026-12-18T10:05:00', reasons: [] }, lastReportAt: null }, credential: 'ic_ejemplo_de_credencial_de_demostracion' },
        { status: 201 },
      );
    }),
  ];
}
