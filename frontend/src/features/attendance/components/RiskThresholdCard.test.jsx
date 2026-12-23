import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { errorBody } from '@/test/fixtures/errors';
import { renderWithProviders } from '@/test/renderWithProviders';
import { RiskThresholdCard } from './RiskThresholdCard';

const API = 'http://localhost:8080';
const toastMock = vi.hoisted(() => ({ success: vi.fn(), warning: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', () => ({ toast: toastMock }));

let saved;
let putStatus;

function mockSettings(nearLimitPercent) {
  saved = [];
  putStatus = 200;
  server.use(
    http.get(`${API}/attendance/risk-threshold-settings`, () => HttpResponse.json({ nearLimitPercent })),
    http.put(`${API}/attendance/risk-threshold-settings`, async ({ request }) => {
      const body = await request.json();
      saved.push(body);
      if (putStatus !== 200) return HttpResponse.json(errorBody('ERROR'), { status: putStatus });
      return HttpResponse.json({ nearLimitPercent: body.nearLimitPercent });
    }),
  );
}

async function typeValue(value) {
  const input = await screen.findByLabelText('Porcentaje de las inasistencias permitidas (%)');
  await userEvent.clear(input);
  await userEvent.type(input, value);
}

beforeEach(() => vi.clearAllMocks());

describe('RiskThresholdCard', () => {
  it('given the current setting, when it loads, then shows it and offers no save button', async () => {
    mockSettings(80);
    renderWithProviders(<RiskThresholdCard />);

    expect(await screen.findByLabelText('Porcentaje de las inasistencias permitidas (%)')).toHaveValue('80');
    expect(screen.queryByRole('button', { name: 'Revisar cambios' })).not.toBeInTheDocument();
  });

  it('given a new value, when reviewing and confirming, then shows today, new and difference and saves it', async () => {
    mockSettings(80);
    renderWithProviders(<RiskThresholdCard />);

    await typeValue('60');
    await userEvent.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    const dialog = await screen.findByRole('alertdialog');
    expect(within(dialog).getByText('80 %')).toBeInTheDocument();
    expect(within(dialog).getByText('60 %')).toBeInTheDocument();
    expect(within(dialog).getByText('-20 puntos')).toBeInTheDocument();
    expect(saved).toEqual([]);

    await userEvent.click(within(dialog).getByRole('button', { name: 'Aplicar umbral' }));

    await waitFor(() => expect(saved).toEqual([{ nearLimitPercent: 60 }]));
    expect(toastMock.success).toHaveBeenCalledWith('Umbral de riesgo guardado');
  });

  it.each(['0', '101', '', 'abc', '5.5'])('given %j, when reviewing, then rejects it without opening the dialog', async (value) => {
    mockSettings(80);
    renderWithProviders(<RiskThresholdCard />);

    await typeValue(value || ' ');
    await userEvent.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    expect(await screen.findByText('Ingresá un número entero entre 1 y 100.')).toBeInTheDocument();
    expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
    expect(saved).toEqual([]);
  });

  it('given the bounds, when saving, then 1 and 100 are accepted', async () => {
    mockSettings(80);
    renderWithProviders(<RiskThresholdCard />);

    await typeValue('100');
    await userEvent.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await userEvent.click(within(await screen.findByRole('alertdialog')).getByRole('button', { name: 'Aplicar umbral' }));

    await waitFor(() => expect(saved).toEqual([{ nearLimitPercent: 100 }]));
  });

  it('given the server fails, when confirming, then shows the error and keeps the draft', async () => {
    mockSettings(80);
    renderWithProviders(<RiskThresholdCard />);
    putStatus = 500;

    await typeValue('70');
    await userEvent.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await userEvent.click(within(await screen.findByRole('alertdialog')).getByRole('button', { name: 'Aplicar umbral' }));

    expect(await screen.findByText('No pudimos guardar el umbral')).toBeInTheDocument();
    expect(screen.getByLabelText('Porcentaje de las inasistencias permitidas (%)')).toHaveValue('70');
  });

  it('given a draft, when discarding, then restores the saved value', async () => {
    mockSettings(80);
    renderWithProviders(<RiskThresholdCard />);

    await typeValue('55');
    await userEvent.click(screen.getByRole('button', { name: 'Descartar' }));

    expect(screen.getByLabelText('Porcentaje de las inasistencias permitidas (%)')).toHaveValue('80');
  });
});
