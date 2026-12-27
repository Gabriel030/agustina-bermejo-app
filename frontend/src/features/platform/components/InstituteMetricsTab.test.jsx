import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { platformInstanceMetricSeries, platformInstanceRoutes } from '@/test/fixtures/platformInstanceReport';
import {
  platformInstanceMetricsFailingHandler,
  platformInstanceMetricsHandler,
  platformInstanceRoutesFailingHandler,
  platformInstanceRoutesHandler,
} from '@/test/mocks/platformInstanceReportHandlers';
import { InstituteMetricsTab } from './InstituteMetricsTab';

const CHART_TITLES = [
  'Pedidos',
  'Errores 5xx',
  'Errores 4xx',
  'Latencia p95',
  'Equipo: CPU y memoria',
  'Equipo: disco',
  'Aplicación: memoria',
  'Base de datos: conexiones',
  'Base de datos: tamaño',
];

const cardOf = async (title) => within((await screen.findByRole('heading', { name: title })).closest('div[class*="rounded"]'));

describe('InstituteMetricsTab', () => {
  it('showsSkeletonsWhileTheSeriesLoad', () => {
    renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    expect(screen.getAllByTestId('chart-skeleton')).toHaveLength(CHART_TITLES.length);
    expect(screen.getByRole('status', { name: 'Cargando las rutas' })).toBeInTheDocument();
  });

  it('showsEveryChartAndTheRangeBarWithTwentyFourHoursSelected', async () => {
    renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    await Promise.all(CHART_TITLES.map((title) => screen.findByRole('heading', { name: title })));
    const range = screen.getByRole('group', { name: 'Rango de tiempo' });
    expect(within(range).getAllByRole('button').map((button) => button.textContent)).toEqual(['1 hora', '24 horas', '7 días', '30 días']);
    expect(within(range).getByRole('button', { name: '24 horas' })).toHaveAttribute('aria-pressed', 'true');
  });

  it('labelsTheClientErrorsChartAsInformativeAndNoOtherOne', async () => {
    renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    expect(await (await cardOf('Errores 4xx')).findByText('Informativo')).toBeInTheDocument();
    await (await cardOf('Errores 5xx')).findByRole('button', { name: 'Ver como tabla' });
    expect(screen.getAllByText('Informativo')).toHaveLength(1);
  });

  it('everyChartCanBeSeenAsATable', async () => {
    renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    const card = await cardOf('Equipo: CPU y memoria');
    await userEvent.setup().click(await card.findByRole('button', { name: 'Ver como tabla' }));
    const table = await card.findByRole('table');
    expect(within(table).getByRole('columnheader', { name: 'CPU' })).toBeInTheDocument();
    expect(within(table).getByRole('columnheader', { name: 'Memoria usada' })).toBeInTheDocument();
    expect(within(table).getAllByText('23,4 %').length).toBeGreaterThan(0);
  });

  it('changingTheRangeAsksForTheStepOfThatRange', async () => {
    const steps = [];
    server.use(
      platformInstanceMetricsHandler((params) => {
        steps.push(params.step);
        return platformInstanceMetricSeries(params);
      }),
    );
    renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    await waitFor(() => expect(steps).toContain(300));

    await userEvent.setup().click(screen.getByRole('button', { name: '7 días' }));

    await waitFor(() => expect(steps).toContain(3600));
    expect(screen.getByRole('button', { name: '7 días' })).toHaveAttribute('aria-pressed', 'true');
  });

  it('showsAnEmptyStateInEveryChartWhenTheInstanceDidNotReport', async () => {
    server.use(
      platformInstanceMetricsHandler((params) => {
        const series = platformInstanceMetricSeries(params);
        return { ...series, points: series.points.map((point) => ({ ...point, value: null })) };
      }),
    );
    renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    await waitFor(() => expect(screen.getAllByText('Sin datos en este rango')).toHaveLength(CHART_TITLES.length));
  });

  it('showsARetryableErrorInTheChartsWhenTheSeriesFail', async () => {
    server.use(platformInstanceMetricsFailingHandler);
    renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    const card = await cardOf('Pedidos');
    expect(await card.findByText('No se pudo cargar')).toBeInTheDocument();
    expect(card.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('explainsThatSomeMetricsAreOnlyKeptSevenDaysInTheThirtyDayRange', async () => {
    renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    await userEvent.setup().click(screen.getByRole('button', { name: '30 días' }));
    const card = await cardOf('Aplicación: memoria');
    expect(await card.findByRole('button', { name: 'Qué muestra Aplicación: memoria' })).toBeInTheDocument();
    expect((await cardOf('Pedidos')).queryByRole('button', { name: 'Qué muestra Pedidos' })).not.toBeInTheDocument();
  });
});

describe('InstituteMetricsTab by health state', () => {
  it('showsAWaitingMessageInsteadOfTheChartsWhenTheInstanceNeverReported', () => {
    renderWithProviders(<InstituteMetricsTab instituteId={1} healthState="NEVER" />);
    expect(screen.getByText('Sin métricas todavía')).toBeInTheDocument();
    expect(screen.getByText('Aparecen después del primer reporte.')).toBeInTheDocument();
    expect(screen.queryByTestId('chart-skeleton')).not.toBeInTheDocument();
    expect(screen.queryByRole('group', { name: 'Rango de tiempo' })).not.toBeInTheDocument();
  });

  it.each(['OFFLINE', 'STALE'])('warnsThatTheSeriesEndWithoutDataWhenTheInstanceIs%s', async (state) => {
    renderWithProviders(<InstituteMetricsTab instituteId={1} healthState={state} />);
    expect(screen.getByText(/Hay un tramo sin datos al final: la instancia dejó de reportar/)).toBeInTheDocument();
    await cardOf('Pedidos');
  });

  it('doesNotWarnWhenTheInstanceIsHealthy', async () => {
    renderWithProviders(<InstituteMetricsTab instituteId={1} healthState="OK" />);
    await cardOf('Pedidos');
    expect(screen.queryByText(/Hay un tramo sin datos/)).not.toBeInTheDocument();
  });
});

describe('InstituteMetricsTab routes', () => {
  const routesSection = async () => within(await screen.findByRole('region', { name: 'Rutas' }));

  it('listsTheRoutesOfTheRangeWithUnmeasuredLatencyAsWithoutMeasure', async () => {
    renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    const section = await routesSection();
    const table = await section.findByRole('table', { name: 'Rutas del rango elegido' });
    expect(within(table).getByText('POST /payments/webhooks/mp')).toBeInTheDocument();
    expect(within(table).getByText('2.100 ms')).toBeInTheDocument();
    expect(within(table).getByText('Sin medir')).toBeInTheDocument();
  });

  it('sortsBySlowestByDefaultAndAsksTheServerForTheChosenOrder', async () => {
    const sorts = [];
    server.use(
      http.get('http://localhost:8080/platform/institutes/:instituteId/routes', ({ request }) => {
        sorts.push(new URL(request.url).searchParams.get('sort'));
        return HttpResponse.json(platformInstanceRoutes());
      }),
    );
    renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    const section = await routesSection();
    expect(section.getByRole('button', { name: 'Más lentas' })).toHaveAttribute('aria-pressed', 'true');

    await userEvent.setup().click(section.getByRole('button', { name: 'Más errores' }));

    await waitFor(() => expect(sorts).toContain('errors'));
    expect(section.getByRole('button', { name: 'Más errores' })).toHaveAttribute('aria-pressed', 'true');
  });

  it('showsAnEmptyStateWhenThereAreNoRoutes', async () => {
    server.use(platformInstanceRoutesHandler(platformInstanceRoutes({ routes: [] })));
    renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    expect(await (await routesSection()).findByText('Sin rutas en este rango')).toBeInTheDocument();
  });

  it('showsARetryableErrorWhenTheRoutesFail', async () => {
    server.use(platformInstanceRoutesFailingHandler);
    renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    const section = await routesSection();
    expect(await section.findByText('No pudimos cargar las rutas')).toBeInTheDocument();
    expect(section.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('explainsWhenTheRoutesStartLaterThanTheChosenRange', async () => {
    renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    await userEvent.setup().click(screen.getByRole('button', { name: '30 días' }));
    expect(await (await routesSection()).findByText('Las rutas se guardan 7 días: la tabla cubre desde el 20/12 16:00.')).toBeInTheDocument();
  });

  it('doesNotExplainCoverageWhenTheTableCoversTheWholeRange', async () => {
    server.use(
      http.get('http://localhost:8080/platform/institutes/:instituteId/routes', ({ request }) =>
        HttpResponse.json(platformInstanceRoutes({ from: new URL(request.url).searchParams.get('from') })),
      ),
    );
    renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    await (await routesSection()).findByRole('table', { name: 'Rutas del rango elegido' });
    expect(screen.queryByText(/Las rutas se guardan 7 días/)).not.toBeInTheDocument();
  });
});
