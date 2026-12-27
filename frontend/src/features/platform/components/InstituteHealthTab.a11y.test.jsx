import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { axe } from '@/test/axe';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { platformInstanceHealth, platformInstanceLastReport, platformInstanceReport, reportedAt } from '@/test/fixtures/platformInstanceReport';
import { platformInstanceHealthHandler } from '@/test/mocks/platformInstanceReportHandlers';
import { InstituteHealthTab } from './InstituteHealthTab';

describe('InstituteHealthTab accessibility', () => {
  it('healthyInstanceHasNoAxeViolations', async () => {
    const { container } = renderWithProviders(<InstituteHealthTab instituteId={1} />);
    await screen.findByRole('heading', { name: /Último reporte hace/ });
    expect(await axe(container)).toHaveNoViolations();
  });

  it('warningInstanceHasNoAxeViolations', async () => {
    server.use(platformInstanceHealthHandler(platformInstanceHealth({ state: 'WARNING', reasons: ['Disco libre 21 % (amarillo < 25 %)'] })));
    const { container } = renderWithProviders(<InstituteHealthTab instituteId={1} />);
    await screen.findByText('Qué requiere atención');
    expect(await axe(container)).toHaveNoViolations();
  });

  it('offlineInstanceHasNoAxeViolations', async () => {
    const report = platformInstanceReport({ receivedAt: reportedAt(900), sampledAt: reportedAt(910) });
    server.use(platformInstanceHealthHandler(platformInstanceHealth({ state: 'OFFLINE', reasons: ['Sin reporte hace 15 min'], lastReport: platformInstanceLastReport({ report }) })));
    const { container } = renderWithProviders(<InstituteHealthTab instituteId={1} />);
    await screen.findByText(/Sin reporte hace/);
    expect(await axe(container)).toHaveNoViolations();
  });
});
