import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { axe } from '@/test/axe';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { platformInstanceLastReport, platformInstanceReport, reportedAt } from '@/test/fixtures/platformInstanceReport';
import { platformInstanceLastReportHandler } from '@/test/mocks/platformInstanceReportHandlers';
import { InstituteHealthTab } from './InstituteHealthTab';

describe('InstituteHealthTab accessibility', () => {
  it('reportWithDataHasNoAxeViolations', async () => {
    const { container } = renderWithProviders(<InstituteHealthTab instituteId={1} />);
    await screen.findByRole('heading', { name: /Último reporte hace/ });
    expect(await axe(container)).toHaveNoViolations();
  });

  it('staleReportHasNoAxeViolations', async () => {
    const report = platformInstanceReport({ receivedAt: reportedAt(900), sampledAt: reportedAt(910) });
    server.use(platformInstanceLastReportHandler(platformInstanceLastReport({ report })));
    const { container } = renderWithProviders(<InstituteHealthTab instituteId={1} />);
    await screen.findByText(/Sin reporte hace/);
    expect(await axe(container)).toHaveNoViolations();
  });
});
