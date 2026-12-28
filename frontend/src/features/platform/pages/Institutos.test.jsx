import { beforeEach, describe, expect, it } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { resetCircuits, setRetrySleep } from '@/api/client';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { instituteHealthStatus, platformOverview } from '@/test/fixtures/platformInstanceReport';
import { platformOverviewFailingHandler, platformOverviewHandler } from '@/test/mocks/platformInstanceReportHandlers';
import { Institutos } from './Institutos';

const API = 'http://localhost:8080';
const INSTITUTES_URL = `${API}/platform/institutes`;

function institute(id, overrides = {}) {
  return {
    id,
    name: `Instituto ${id}`,
    webAddress: `https://instituto${id}.example.org`,
    environment: 'PROD',
    hostLabel: null,
    appVersion: '1.42.0',
    lastSeenAt: '2026-12-18T10:02:00',
    connectionState: 'CONNECTED',
    health: instituteHealthStatus(),
    lastReportAt: '2026-12-18T10:02:00',
    modules: [{ code: 'BILLING', enabled: true, mode: 'FULL', version: 3 }],
    pendingChanges: [],
    ...overrides,
  };
}

function listInstitutesFilteredByEnvironment(institutes) {
  return http.get(INSTITUTES_URL, ({ request }) => {
    const environment = new URL(request.url).searchParams.get('environment');
    return HttpResponse.json(institutes.filter((item) => !environment || item.environment === environment));
  });
}

function renderPage() {
  return renderWithProviders(
    <Routes>
      <Route path="/platform_admin/institutos" element={<Institutos />} />
      <Route path="/platform_admin/institutos/nuevo" element={<p>Pantalla de alta</p>} />
      <Route path="/platform_admin/institutos/:instituteId" element={<p>Detalle abierto</p>} />
    </Routes>,
    { route: '/platform_admin/institutos' },
  );
}

describe('Institutos', () => {
  beforeEach(() => {
    resetCircuits();
    setRetrySleep(async () => {});
  });

  it('listsInstitutesWithConnectionStateAndPendingChanges', async () => {
    server.use(
      http.get(INSTITUTES_URL, () =>
        HttpResponse.json([
          institute(1),
          institute(2, { connectionState: 'OFFLINE', health: instituteHealthStatus('OFFLINE', ['Sin reporte hace 20 min (umbral: 15 min)']), pendingChanges: [{ changeId: 5, code: 'ANALYTICS', enabled: true, requestedAt: '2026-12-18T10:00:00' }] }),
        ]),
      ),
    );
    renderPage();

    expect(await screen.findByRole('heading', { name: 'Institutos' })).toBeInTheDocument();
    expect(await screen.findByText('Instituto 1')).toBeInTheDocument();
    expect(screen.getAllByText('Todo bien').length).toBeGreaterThan(0);
    expect(screen.getAllByText('Sin conexión').length).toBeGreaterThan(0);
    expect(screen.getByText('Sin reporte hace 20 min (umbral: 15 min)')).toBeInTheDocument();
    expect(screen.getByText('1 cambio pendiente')).toBeInTheDocument();
    expect(screen.getAllByText('Facturación').length).toBeGreaterThan(0);
  });

  it('showsTheProductionInstitutesByDefaultAndSwitchesToDevelopment', async () => {
    server.use(
      listInstitutesFilteredByEnvironment([
        institute(1),
        institute(3),
        institute(2, { name: 'Instituto Dev', webAddress: 'http://100.120.176.45:8081', environment: 'DEV' }),
      ]),
    );
    const user = userEvent.setup();
    renderPage();

    expect(await screen.findByText('Instituto 1')).toBeInTheDocument();
    expect(screen.getByText('Instituto 3')).toBeInTheDocument();
    expect(screen.queryByText('Instituto Dev')).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Todos/ })).toHaveTextContent(/Todos\s*2/);

    await user.click(screen.getByRole('tab', { name: 'Desarrollo' }));

    expect(await screen.findByText('Instituto Dev')).toBeInTheDocument();
    expect(screen.queryByText('Instituto 1')).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Todos/ })).toHaveTextContent(/Todos\s*1/);
  });

  it('showsTheEmptyStateOfTheSelectedEnvironment', async () => {
    server.use(listInstitutesFilteredByEnvironment([institute(1)]));
    const user = userEvent.setup();
    renderPage();

    await screen.findByText('Instituto 1');
    await user.click(screen.getByRole('tab', { name: 'Desarrollo' }));

    expect(await screen.findByText('Todavía no registraste ningún instituto en desarrollo')).toBeInTheDocument();
  });

  it('showsTheHostLabelNextToTheWebAddress', async () => {
    server.use(listInstitutesFilteredByEnvironment([institute(1, { hostLabel: 'pc-servidor' })]));
    renderPage();

    expect(await screen.findByText(/https:\/\/instituto1\.example\.org · pc-servidor/)).toBeInTheDocument();
  });

it('filtersOfflineInstitutesFromTheSegmentedControl', async () => {
  server.use(http.get(INSTITUTES_URL, () => HttpResponse.json([institute(1), institute(2, { health: instituteHealthStatus('OFFLINE') })])));
  const user = userEvent.setup();
  renderPage();

  await screen.findByText('Instituto 1');
  await user.click(screen.getByRole('button', { name: /Sin conexión/ }));
  expect(screen.queryByText('Instituto 1')).not.toBeInTheDocument();
  expect(screen.getByText('Instituto 2')).toBeInTheDocument();
});

it('filtersInstitutesThatNeedAttentionIncludingWarningCriticalAndDelayed', async () => {
  const institutes = [
    institute(1),
    institute(2, { health: instituteHealthStatus('WARNING') }),
    institute(3, { health: instituteHealthStatus('CRITICAL') }),
    institute(4, { health: instituteHealthStatus('STALE') }),
    institute(5, { health: instituteHealthStatus('OFFLINE') }),
  ];
  server.use(http.get(INSTITUTES_URL, () => HttpResponse.json(institutes)));
  const user = userEvent.setup();
  renderPage();

  await screen.findByText('Instituto 1');
  await user.click(screen.getByRole('button', { name: /Con atención/ }));
  expect(screen.queryByText('Instituto 1')).not.toBeInTheDocument();
  expect(screen.queryByText('Instituto 5')).not.toBeInTheDocument();
  ['Instituto 2', 'Instituto 3', 'Instituto 4'].forEach((name) => expect(screen.getByText(name)).toBeInTheDocument());
});

it('computesTheFilterCountersOnTheSelectedEnvironmentOnly', async () => {
  server.use(
    listInstitutesFilteredByEnvironment([
      institute(1, { health: instituteHealthStatus('WARNING') }),
      institute(2, { environment: 'DEV', health: instituteHealthStatus('OFFLINE') }),
      institute(3, { environment: 'DEV', health: instituteHealthStatus('OFFLINE') }),
    ]),
  );
  const user = userEvent.setup();
  renderPage();

  await screen.findByText('Instituto 1');
  expect(screen.getByRole('button', { name: /Con atención/ })).toHaveTextContent(/Con atención\s*1/);
  expect(screen.getByRole('button', { name: /Sin conexión/ })).toHaveTextContent(/Sin conexión\s*0/);

  await user.click(screen.getByRole('tab', { name: 'Desarrollo' }));
  await screen.findByText('Instituto 2');
  expect(screen.getByRole('button', { name: /Con atención/ })).toHaveTextContent(/Con atención\s*0/);
  expect(screen.getByRole('button', { name: /Sin conexión/ })).toHaveTextContent(/Sin conexión\s*2/);
});

it('showsTheLastReportAgeInsteadOfAnAbsoluteDate', async () => {
  const reportedFiveMinutesAgo = new Date(Date.now() - 5 * 60 * 1000).toISOString();
  server.use(http.get(INSTITUTES_URL, () => HttpResponse.json([institute(1, { lastReportAt: reportedFiveMinutesAgo }), institute(2, { lastReportAt: null, health: instituteHealthStatus('NEVER') })])));
  renderPage();

  expect(await screen.findByText('hace 5 min')).toBeInTheDocument();
  expect(screen.getByText('Nunca')).toBeInTheDocument();
});

it('showsTheOverviewStripWithCountsPerStateAndTheInstancesThatNeedAttention', async () => {
  server.use(http.get(INSTITUTES_URL, () => HttpResponse.json([institute(1)])), platformOverviewHandler());
  renderPage();

  const strip = within(await screen.findByRole('region', { name: 'Resumen de salud de Producción' }));
  expect(strip.getByText('Reporte atrasado')).toBeInTheDocument();
  expect(strip.getByRole('heading', { name: 'Requieren atención' })).toBeInTheDocument();
  expect(strip.getByRole('link', { name: 'Instituto Norte' })).toHaveAttribute('href', '/platform_admin/institutos/2');
  expect(strip.getByText('Disco libre 21 % (amarillo < 25 %) (+1)')).toBeInTheDocument();
});

it('hidesTheAttentionListWhenNothingNeedsAttention', async () => {
  server.use(http.get(INSTITUTES_URL, () => HttpResponse.json([institute(1)])), platformOverviewHandler(platformOverview({ total: 1, counts: { OK: 1, WARNING: 0, CRITICAL: 0, STALE: 0, OFFLINE: 0, NEVER: 0 }, attention: [] })));
  renderPage();

  const strip = within(await screen.findByRole('region', { name: 'Resumen de salud de Producción' }));
  expect(strip.queryByRole('heading', { name: 'Requieren atención' })).not.toBeInTheDocument();
});

it('showsARetryableErrorWhenTheOverviewFailsWithoutBlockingTheList', async () => {
  server.use(http.get(INSTITUTES_URL, () => HttpResponse.json([institute(1)])), platformOverviewFailingHandler);
  renderPage();

  expect(await screen.findByText('No pudimos cargar el resumen de salud')).toBeInTheDocument();
  expect(screen.getByText('Instituto 1')).toBeInTheDocument();
});

  it('showsTheEmptyStateWithARegisterAction', async () => {
    server.use(http.get(INSTITUTES_URL, () => HttpResponse.json([])));
    renderPage();

    expect(await screen.findByText('Todavía no registraste ningún instituto en producción')).toBeInTheDocument();
    expect(screen.queryByRole('group', { name: 'Filtrar por estado de salud' })).not.toBeInTheDocument();
  });

  it('explainsThatThePanelIsNotEnabledWhenTheServerAnswersNotFound', async () => {
    server.use(http.get(INSTITUTES_URL, () => HttpResponse.json({ code: 'NOT_FOUND', retryable: false }, { status: 404 })));
    renderPage();

    expect(await screen.findByText('El panel central no está activado en esta instalación')).toBeInTheDocument();
  });

  it('showsALoadErrorWithRetry', async () => {
    server.use(http.get(INSTITUTES_URL, () => HttpResponse.json({ code: 'INTERNAL_ERROR', retryable: false }, { status: 500 })));
    renderPage();

    expect(await screen.findByText('No pudimos cargar los institutos.')).toBeInTheDocument();
  });

  it('opensTheNewInstitutePageFromTheRegisterAction', async () => {
    server.use(http.get(INSTITUTES_URL, () => HttpResponse.json([institute(1)])));
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('button', { name: /Registrar instituto/ }));

    expect(await screen.findByText('Pantalla de alta')).toBeInTheDocument();
  });

  it('opensTheDetailWhenARowIsClicked', async () => {
    server.use(http.get(INSTITUTES_URL, () => HttpResponse.json([institute(1)])));
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByText('Instituto 1'));
    expect(await screen.findByText('Detalle abierto')).toBeInTheDocument();
  });
});
