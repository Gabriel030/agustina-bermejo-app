import { cloneElement } from 'react';
import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ProjectionTab } from './ProjectionTab';
import { historyRowsOf, meanAbsoluteDeviation } from './historyView';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const toastMock = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', () => ({ toast: toastMock }));

vi.mock('recharts', async (importOriginal) => {
  const original = await importOriginal();
  return { ...original, ResponsiveContainer: ({ children }) => cloneElement(children, { width: 640, height: 260 }) };
});

const API = 'http://localhost:8080';
const FILTERS = { currency: 'ARS', currencyPending: false };
const ars = (amount) => ({ amount, currency: 'ARS' });

function grantPermissions(...permissionCodes) {
  server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })));
}

describe('historyView', () => {
  it('given snapshots with and without closed months, when rows are built, then only the ones with a deviation appear oldest first', () => {
    const snapshots = [
      { id: 2, cutoffDate: '2026-12-21', deviation: null },
      { id: 1, cutoffDate: '2026-11-21', deviation: { expected: ars('100.00'), collected: ars('90.00'), difference: ars('-10.00') } },
    ];

    const rows = historyRowsOf(snapshots);

    expect(rows.map((row) => row.id)).toEqual([1]);
    expect(rows[0].percent).toBeCloseTo(-10);
  });

  it('given deviations in both directions, when the mean is computed, then it averages the absolute values', () => {
    expect(meanAbsoluteDeviation([{ percent: 10 }, { percent: -20 }])).toBe(15);
  });

  it('given no rows, when the mean is computed, then it is null', () => {
    expect(meanAbsoluteDeviation([])).toBeNull();
  });
});

describe('ProjectionTab history', () => {
  it('given saved snapshots, when the tab loads, then it shows the history table with the mean deviation', async () => {
    renderWithProviders(<ProjectionTab filters={FILTERS} />);

    expect(await screen.findByText(/Desvío medio/)).toBeInTheDocument();
    expect(screen.getAllByText(/Foto de /).length).toBeGreaterThan(0);
    expect(screen.getByText('Una foto por mes, para ver cuánto se desvió cada proyección')).toBeInTheDocument();
  });

  it('given no permission to save, when the tab loads, then there is no save button', async () => {
    grantPermissions('billing.read_billing_metrics');
    renderWithProviders(<ProjectionTab filters={FILTERS} />);

    await screen.findByText('Es un techo.');
    expect(screen.queryByRole('button', { name: 'Guardar foto del mes' })).not.toBeInTheDocument();
  });

  it('given the save permission, when the snapshot is saved, then the month and scenario are announced', async () => {
    const user = userEvent.setup();
    grantPermissions('billing.save_forecast_snapshot');
    renderWithProviders(<ProjectionTab filters={{ ...FILTERS, programId: 15 }} />);

    await user.click(await screen.findByRole('button', { name: 'Guardar foto del mes' }));

    await waitFor(() => expect(toastMock.success.mock.calls.concat(toastMock.error.mock.calls).flat().join("|")).toMatch(/Foto del mes guardada: dic.* 26, escenario Base/i));
  });

  it('given a snapshot already saved this month, when saving again, then the domain message is shown', async () => {
    const user = userEvent.setup();
    grantPermissions('billing.save_forecast_snapshot');
    server.use(http.post(`${API}/billing/forecast/snapshots`, () => HttpResponse.json({ code: 'FORECAST_SNAPSHOT_ALREADY_SAVED', requestId: 'req-test-0001', retryable: false, violations: [] }, { status: 409 })));
    renderWithProviders(<ProjectionTab filters={FILTERS} />);

    await user.click(await screen.findByRole('button', { name: 'Guardar foto del mes' }));

    await waitFor(() => expect(toastMock.error).toHaveBeenCalledWith(expect.stringContaining('Ya guardaste una foto de la proyección')));
  });
});
