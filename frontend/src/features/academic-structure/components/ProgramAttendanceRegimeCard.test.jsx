import { describe, expect, it } from 'vitest';
import { screen, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ProgramAttendanceRegimeCard } from './ProgramAttendanceRegimeCard';

const API = 'http://localhost:8080';
const REGIME_URL = `${API}/programs/6/attendance-regime`;

function mockRegime(regime) {
  server.use(http.get(REGIME_URL, () => HttpResponse.json({ programId: 6, ...regime })));
}

function renderCard() {
  return renderWithProviders(<ProgramAttendanceRegimeCard programId="6" />);
}

describe('ProgramAttendanceRegimeCard', () => {
  it('nonDirectorSeesTheSameFormDisabledWithTheCurrentOptionMarked', async () => {
    mockRegime({ regime: 'PER_HOUR', classHourMinutes: 40 });
    renderCard();

    const perHour = await screen.findByRole('radio', { name: /Por hora cátedra/ });
    expect(perHour).toBeChecked();
    expect(perHour).toBeDisabled();
    expect(screen.getByRole('radio', { name: /Por clase/ })).toBeDisabled();
    expect(within(perHour.closest('label')).getByText('Vigente')).toBeInTheDocument();
    expect(screen.getByLabelText(/Duración de la hora cátedra/)).toHaveValue('40');
    expect(screen.getByLabelText(/Duración de la hora cátedra/)).toBeDisabled();
    expect(screen.getByText('Solo lectura.')).toBeInTheDocument();
    expect(screen.getByText(/El régimen lo define la Dirección/)).toBeInTheDocument();
    expect(screen.getByText('Solo lectura')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toHaveAttribute('aria-disabled', 'true');
    expect(screen.queryByText('Cambiar el régimen recalcula las inasistencias')).not.toBeInTheDocument();
  });

  it('showsNoAccessWhenTheServerAnswersForbidden', async () => {
    server.use(http.get(REGIME_URL, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderCard();

    expect(await screen.findByText(/No tenés permiso para ver el régimen de asistencia de esta carrera/)).toBeInTheDocument();
    expect(screen.queryByRole('radio')).not.toBeInTheDocument();
    expect(screen.queryByText('Solo lectura.')).not.toBeInTheDocument();
  });

  it('offersRetryWhenTheRegimeFailsToLoad', async () => {
    server.use(http.get(REGIME_URL, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderCard();

    expect(await screen.findByText('No pudimos cargar el régimen de asistencia')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });
});
