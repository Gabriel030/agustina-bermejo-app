import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import { axe } from '@/test/axe';
import { renderWithProviders } from '@/test/renderWithProviders';
import { healthAreas, platformInstanceHealth, platformInstanceReport } from '@/test/fixtures/platformInstanceReport';
import { InstituteHealthTab } from './InstituteHealthTab';

const healthQuery = vi.hoisted(() => ({ current: null }));

vi.mock('@/features/platform/hooks/useInstituteHealth', () => ({
  useInstituteHealth: () => healthQuery.current,
}));

const loaded = (data) => ({ isLoading: false, isError: false, data });

describe('InstituteHealthTab with null contract fields', () => {
  beforeEach(() => {
    healthQuery.current = loaded(platformInstanceHealth({ state: 'NEVER', lastReport: { report: null, lastHour: null } }));
  });

  it('showsEmptyStateWhenTheInstanceNeverReported', () => {
    renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(screen.getByText('Cargá la credencial en el .env de esa instalación y reiniciá el backend. El primer reporte llega en un minuto.')).toBeInTheDocument();
  });

  it('neverReportedStateHasNoAxeViolations', async () => {
    const { container } = renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(await axe(container)).toHaveNoViolations();
  });

  it('showsNoDataForNullFieldsAndMissingLastHour', async () => {
    const host = { cpuPercent: 10, load1: null, memTotalBytes: null, memAvailableBytes: null, diskTotalBytes: null, diskFreeBytes: null, uptimeSeconds: null };
    healthQuery.current = loaded(platformInstanceHealth({ areas: healthAreas({ HOST: { state: 'WARNING' } }), lastReport: { report: platformInstanceReport({ host }), lastHour: null } }));
    const { container } = renderWithProviders(<InstituteHealthTab instituteId={1} />);
    expect(screen.getAllByText('Sin dato').length).toBeGreaterThanOrEqual(4);
    expect(screen.getByText('Todavía no hay datos de la última hora.')).toBeInTheDocument();
    expect(await axe(container)).toHaveNoViolations();
  });
});
