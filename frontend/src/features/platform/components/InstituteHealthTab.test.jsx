import { describe, expect, it } from 'vitest';
import { screen, within } from '@testing-library/react';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { platformInstanceHealth, platformInstanceLastReport, platformInstanceReport, reportedAt } from '@/test/fixtures/platformInstanceReport';
import {
  platformInstanceHealthFailingHandler,
  platformInstanceHealthForbiddenHandler,
  platformInstanceHealthHandler,
  platformInstanceHealthNotFoundHandler,
} from '@/test/mocks/platformInstanceReportHandlers';
import { InstituteHealthTab } from './InstituteHealthTab';

const section = async (name) => within(await screen.findByRole('region', { name }));

const serveHealth = (overrides) => server.use(platformInstanceHealthHandler(platformInstanceHealth(overrides)));

const areaSummary = async () => within(await screen.findByRole('group', { name: 'Resumen por área' }));

describe('InstituteHealthTab', () => {
  it('showsLoadingSkeletonWhileTheHealthLoads', () => {
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(screen.getByRole('status', { name: 'Cargando la salud del instituto' })).toBeInTheDocument();
  });

  it('showsTheAgeOfTheLastReport', async () => {
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(await screen.findByRole('heading', { name: 'Último reporte hace menos de 1 min' })).toBeInTheDocument();
    expect(screen.queryByText(/Sin reporte hace/)).not.toBeInTheDocument();
  });

  it('showsServerFiguresWithSizesAndPercentages', async () => {
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    const server = await section('Servidor');
    expect(server.getByText('23,4 %')).toBeInTheDocument();
    expect(server.getByText('9 GB de 16 GB (56,3 %)')).toBeInTheDocument();
    expect(server.getByText('14 d 0 h')).toBeInTheDocument();
  });

  it('showsDatabaseAndApplicationFigures', async () => {
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    const database = await section('Base de datos');
    expect(database.getByText('3 de 20')).toBeInTheDocument();
    expect(database.getByText('V635')).toBeInTheDocument();
    const application = await section('Aplicación');
    expect(application.getByText('384 MB de 768 MB (50 %)')).toBeInTheDocument();
  });

  it('showsUnmeasuredLatenciesAsWithoutMeasure', async () => {
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    const http = await section('HTTP');
    expect(http.getAllByText('Sin medir')).toHaveLength(3);
    expect(screen.getByRole('table', { name: 'Rutas con más tráfico' })).toBeInTheDocument();
  });

  it('showsLastHourSummary', async () => {
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    const lastHour = await section('Última hora');
    expect(lastHour.getByText('24.500')).toBeInTheDocument();
    expect(lastHour.getByText('71,5 %')).toBeInTheDocument();
  });

  it('showsFourAreaSummariesWithGoodVerdictWhenEverythingIsFine', async () => {
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    const summary = await areaSummary();
    ['Servidor', 'Base de datos', 'Aplicación', 'Backup'].forEach((title) => expect(summary.getByRole('heading', { name: title })).toBeInTheDocument());
    expect(summary.getAllByText('Bien')).toHaveLength(4);
    expect(screen.getByText('Todo en orden. Ninguna señal pasó su umbral.')).toBeInTheDocument();
  });

  it('showsKeyFiguresInsideTheAreaSummaries', async () => {
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    const summary = await areaSummary();
    expect(summary.getByText('CPU 23,4 %')).toBeInTheDocument();
    expect(summary.getByText('Disco libre 63 %')).toBeInTheDocument();
    expect(summary.getByText('Pool 3 de 20')).toBeInTheDocument();
    expect(summary.getByText('Errores 5xx 2')).toBeInTheDocument();
  });

  it('listsTheReasonsAsTextWhenTheStateNeedsAttention', async () => {
    serveHealth({ state: 'WARNING', reasons: ['Memoria disponible 12 % (amarillo < 15 %)', 'p95 1,3 s (amarillo > 1 s)'] });
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(await screen.findByText('Qué requiere atención')).toBeInTheDocument();
    expect(screen.getByText('Memoria disponible 12 % (amarillo < 15 %)')).toBeInTheDocument();
    expect(screen.getByText('p95 1,3 s (amarillo > 1 s)')).toBeInTheDocument();
    expect(screen.queryByText('Bien')).not.toBeInTheDocument();
  });

  it('showsNoCurrentDataInEveryAreaWhenTheInstanceIsOffline', async () => {
    const report = platformInstanceReport({ receivedAt: reportedAt(600), sampledAt: reportedAt(610) });
    serveHealth({ state: 'OFFLINE', reasons: ['Sin reporte hace 10 min (umbral: 15 min)'], lastReport: platformInstanceLastReport({ report }) });
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(await screen.findByText('Sin reporte hace 10 min; los datos son del último reporte')).toBeInTheDocument();
    const summary = await areaSummary();
    expect(summary.getAllByText('Sin dato actual')).toHaveLength(4);
    expect(screen.queryByText('Bien')).not.toBeInTheDocument();
  });

  it('warnsAboutADelayedReportWithoutClaimingEveryAreaIsFine', async () => {
    const report = platformInstanceReport({ receivedAt: reportedAt(200), sampledAt: reportedAt(210) });
    serveHealth({ state: 'STALE', reasons: ['Reporte atrasado'], lastReport: platformInstanceLastReport({ report }) });
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(await screen.findByText('Sin reporte hace 3 min; los datos son del último reporte')).toBeInTheDocument();
    expect(screen.queryByText('Bien')).not.toBeInTheDocument();
  });

it('namesTheCurrentStateNextToTheReportAge', async () => {
  serveHealth({ state: 'CRITICAL', reasons: [] });
  renderWithProviders(<InstituteHealthTab instituteId={1} />);
  expect(await screen.findByText('Crítico')).toBeInTheDocument();
});

it('offersTheDiagnosisGuideWhenTheInstanceIsOffline', async () => {
  serveHealth({ state: 'OFFLINE', reasons: ['Sin reporte hace 20 min'] });
  renderWithProviders(<InstituteHealthTab instituteId={1} />);
  expect(await screen.findByText('Cómo diagnosticarlo')).toBeInTheDocument();
  expect(screen.getByText('Ya salió el aviso por Telegram.')).toBeInTheDocument();
});

it('showsAvailabilityOfTheLastSevenAndThirtyDays', async () => {
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    const availability = await section('Disponibilidad');
    expect(availability.getByText('99,5 %')).toBeInTheDocument();
    expect(availability.getByText('98,3 %')).toBeInTheDocument();
  });

  it('showsNoDataWhenAvailabilityIsNotComputable', async () => {
    serveHealth({ availability7dPercent: null, availability30dPercent: null });
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    const availability = await section('Disponibilidad');
    expect(availability.getAllByText('Sin dato')).toHaveLength(2);
  });

  it('listsRecentStateChangesWithTheirReasons', async () => {
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    const history = await section('Historial de estados');
    expect(history.getByText('Atención a Todo bien')).toBeInTheDocument();
    expect(history.getByText('Todo bien a Atención')).toBeInTheDocument();
    expect(history.getByText('Primer estado: Todo bien')).toBeInTheDocument();
    expect(history.getByText('Disco libre 21 % (amarillo < 25 %)')).toBeInTheDocument();
  });

  it('showsEmptyHistoryWhenThereAreNoStateChanges', async () => {
    serveHealth({ recentEvents: [] });
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(await screen.findByText('Todavía no hubo cambios de estado')).toBeInTheDocument();
  });

  it('marksPartialReports', async () => {
    serveHealth({ lastReport: platformInstanceLastReport({ report: platformInstanceReport({ partial: true }) }) });
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(await screen.findByText('Reporte parcial')).toBeInTheDocument();
  });

  it('showsRetryableErrorWhenTheServerFails', async () => {
    server.use(platformInstanceHealthFailingHandler);
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(await screen.findByText('No pudimos cargar la salud del instituto')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it.each([
    ['notFound', platformInstanceHealthNotFoundHandler, 'No encontramos lo que buscabas'],
    ['forbidden', platformInstanceHealthForbiddenHandler, 'No pudimos cargar la salud del instituto'],
  ])('showsErrorStateWhen%s', async (_name, handler, title) => {
    server.use(handler);
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(await screen.findByText(title)).toBeInTheDocument();
  });
});
