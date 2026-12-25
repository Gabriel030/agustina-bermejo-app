export const FEEDBACK_ID = '0b9f6a52-5f0a-4b53-9a52-9a7d1d2f3c10';

export const platformFeedbackItem = (overrides = {}) => ({
  id: FEEDBACK_ID,
  instituteId: 1,
  instituteName: 'Instituto San Martín',
  environment: 'PROD',
  status: 'NEW',
  title: 'No puedo cargar la nota',
  activeRole: 'DOCENTE',
  aboutScreen: true,
  screenPattern: '/docente/comisiones/:id/notas',
  screenName: 'Notas de la comisión',
  submittedAt: '2026-12-20T14:30:00Z',
  ...overrides,
});

export const platformFeedbackCounts = (overrides = {}) => ({ NEW: 0, SEEN: 0, RESOLVED: 0, ...overrides });

export const platformFeedbackFacets = (overrides = {}) => ({
  screen: [{ pattern: '/docente/comisiones/:id/notas', name: 'Notas de la comisión' }],
  institute: [
    { id: 1, name: 'Instituto San Martín' },
    { id: 2, name: 'Instituto Belgrano' },
  ],
  environment: ['PROD', 'DEV'],
  role: ['DOCENTE', 'DIRECTOR'],
  ...overrides,
});

export const platformFeedbackPage = (items = [], overrides = {}) => ({
  items,
  page: 0,
  size: 20,
  totalPages: items.length ? 1 : 0,
  totalCount: items.length,
  counts: platformFeedbackCounts({ NEW: items.filter((item) => item.status === 'NEW').length }),
  facets: platformFeedbackFacets(),
  ...overrides,
});

export const platformFeedbackDetail = (overrides = {}) => ({
  id: FEEDBACK_ID,
  instituteId: 1,
  instituteName: 'Instituto San Martín',
  environment: 'PROD',
  status: 'SEEN',
  title: 'No puedo cargar la nota',
  detail: 'Al guardar la nota me dice error.\n<b>No es negrita</b> https://ejemplo.org/x',
  activeRole: 'DOCENTE',
  aboutScreen: true,
  screenPattern: '/docente/comisiones/:id/notas',
  screenName: 'Notas de la comisión',
  reporterName: 'Marcela Quiroga',
  reporterEmail: 'marcela@example.org',
  clientContext: { viewport: '390x844', dpr: 3, pwa: true, theme: 'dark', online: true, browser: 'Chrome 131', appVersion: '1.42.0' },
  recentErrors: [{ at: '2026-12-20T14:29:10Z', scope: 'api', name: 'ApiError', message: 'Falló el pedido', status: 500, code: 'INTERNAL_ERROR', requestId: 'req-77' }],
  appVersion: '1.42.0',
  backendVersion: '1.42.1',
  submittedAt: '2026-12-20T14:30:00Z',
  receivedAt: '2026-12-20T14:30:05Z',
  statusChangedAt: '2026-12-21T09:00:00Z',
  attachments: [
    { position: 0, contentType: 'image/png', sizeBytes: 2048, state: 'AVAILABLE' },
    { position: 1, contentType: 'image/jpeg', sizeBytes: 4096, state: 'PENDING' },
  ],
  notes: [],
  ...overrides,
});

export const platformFeedbackNote = (overrides = {}) => ({
  id: '5c1d0a52-5f0a-4b53-9a52-9a7d1d2f3c11',
  body: 'Le escribo mañana',
  authorName: 'Gabriel Antonietti',
  createdAt: '2026-12-21T10:00:00Z',
  ...overrides,
});
