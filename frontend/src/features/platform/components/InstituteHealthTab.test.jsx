import { describe, expect, it } from 'vitest';
import { screen, within } from '@testing-library/react';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { platformInstanceLastReport, platformInstanceReport, reportedAt } from '@/test/fixtures/platformInstanceReport';
import {
  platformInstanceLastReportFailingHandler,
  platformInstanceLastReportForbiddenHandler,
  platformInstanceLastReportHandler,
  platformInstanceLastReportNotFoundHandler,
} from '@/test/mocks/platformInstanceReportHandlers';
import { InstituteHealthTab } from './InstituteHealthTab';

const section = async (name) => within(await screen.findByRole('region', { name }));

describe('InstituteHealthTab', () => {
  it('showsLoadingSkeletonWhileTheReportLoads', () => {
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(screen.getByRole('status', { name: 'Cargando el último reporte' })).toBeInTheDocument();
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

  it('warnsWhenTheReportIsOlderThanThreeIntervals', async () => {
    const report = platformInstanceReport({ receivedAt: reportedAt(600), sampledAt: reportedAt(610) });
    server.use(platformInstanceLastReportHandler(platformInstanceLastReport({ report })));
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(await screen.findByText('Sin reporte hace 10 min; los datos son del último reporte')).toBeInTheDocument();
    expect(screen.queryByText('Bien')).not.toBeInTheDocument();
  });

  it('marksPartialReports', async () => {
    server.use(platformInstanceLastReportHandler(platformInstanceLastReport({ report: platformInstanceReport({ partial: true }) })));
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(await screen.findByText('Reporte parcial')).toBeInTheDocument();
  });

  it('showsRetryableErrorWhenTheServerFails', async () => {
    server.use(platformInstanceLastReportFailingHandler);
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(await screen.findByText('No pudimos cargar el último reporte')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it.each([
    ['notFound', platformInstanceLastReportNotFoundHandler, 'No encontramos lo que buscabas'],
    ['forbidden', platformInstanceLastReportForbiddenHandler, 'No pudimos cargar el último reporte'],
  ])('showsErrorStateWhen%s', async (_name, handler, title) => {
    server.use(handler);
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(await screen.findByText(title)).toBeInTheDocument();
  });
});
