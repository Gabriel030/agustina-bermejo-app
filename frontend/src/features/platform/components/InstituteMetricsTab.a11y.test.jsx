import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { axe } from '@/test/axe';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { platformInstanceMetricsFailingHandler } from '@/test/mocks/platformInstanceReportHandlers';
import { InstituteMetricsTab } from './InstituteMetricsTab';

describe('InstituteMetricsTab accessibility', () => {
  it('loadedTabHasNoAxeViolations', async () => {
    const { container } = renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    await screen.findByRole('table', { name: 'Rutas del rango elegido' });
    expect(await axe(container)).toHaveNoViolations();
  });

  it('tabWithFailedChartsHasNoAxeViolations', async () => {
    server.use(platformInstanceMetricsFailingHandler);
    const { container } = renderWithProviders(<InstituteMetricsTab instituteId={1} />);
    await screen.findAllByText('No se pudo cargar');
    expect(await axe(container)).toHaveNoViolations();
  });
});
