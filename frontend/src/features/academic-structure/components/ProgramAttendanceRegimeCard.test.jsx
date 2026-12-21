import { describe, expect, it } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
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

function recordPuts(respond = (body) => HttpResponse.json({ programId: 6, ...body })) {
  const received = [];
  server.use(
    http.put(REGIME_URL, async ({ request }) => {
      const body = await request.json();
      received.push(body);
      return respond(body);
    }),
  );
  return received;
}

function renderCard(canEdit = true) {
  return renderWithProviders(<ProgramAttendanceRegimeCard programId="6" canEdit={canEdit} />);
}

async function switchToPerHour(user, minutes) {
  await user.click(await screen.findByRole('radio', { name: /Por hora cátedra/ }));
  const input = screen.getByLabelText(/Duración de la hora cátedra/);
  await user.clear(input);
  await user.type(input, minutes);
}

describe('ProgramAttendanceRegimeCard', () => {
  it('directorChangesRegimeAndConfirmsInTwoSteps', async () => {
    mockRegime({ regime: 'PER_CLASS', classHourMinutes: null });
    const received = recordPuts();
    const user = userEvent.setup();
    renderCard();

    await switchToPerHour(user, '45');
    expect(screen.getByText('1 cambio por aplicar')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    expect(await screen.findByRole('heading', { name: 'Qué cambia' })).toHaveFocus();
    const regimeRow = screen.getByRole('group', { name: 'Régimen de asistencia' });
    expect(within(regimeRow).getByText('Por clase')).toBeInTheDocument();
    expect(within(regimeRow).getByText('Por hora cátedra')).toBeInTheDocument();
    expect(within(regimeRow).getByText('Cambia')).toBeInTheDocument();
    const minutesRow = screen.getByRole('group', { name: 'Duración de la hora cátedra' });
    expect(within(minutesRow).getByText('45 min')).toBeInTheDocument();
    expect(within(minutesRow).getByText('Se agrega')).toBeInTheDocument();
    expect(screen.getByText('Afecta a las inasistencias ya registradas')).toBeInTheDocument();
    expect(received).toHaveLength(0);

    await user.click(screen.getByRole('button', { name: 'Confirmar y guardar' }));

    expect(await screen.findByText('Sin cambios por aplicar')).toBeInTheDocument();
    expect(received).toEqual([{ regime: 'PER_HOUR', classHourMinutes: 45 }]);
    expect(screen.getByRole('radio', { name: /Por hora cátedra/ })).toBeChecked();
  });

  it('goingBackFromConfirmStepKeepsTheDraftAndSavesNothing', async () => {
    mockRegime({ regime: 'PER_HOUR', classHourMinutes: 40 });
    const received = recordPuts();
    const user = userEvent.setup();
    renderCard();

    await user.click(await screen.findByRole('radio', { name: /Por clase/ }));
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    const minutesRow = await screen.findByRole('group', { name: 'Duración de la hora cátedra' });
    expect(within(minutesRow).getByText('Se quita')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Volver' }));

    expect(screen.queryByRole('heading', { name: 'Qué cambia' })).not.toBeInTheDocument();
    expect(screen.getByRole('radio', { name: /Por clase/ })).toBeChecked();
    expect(screen.getByText('1 cambio por aplicar')).toBeInTheDocument();
    expect(received).toHaveLength(0);
  });

  it('discardRestoresTheSavedRegime', async () => {
    mockRegime({ regime: 'PER_CLASS', classHourMinutes: null });
    const user = userEvent.setup();
    renderCard();

    await switchToPerHour(user, '60');
    await user.click(screen.getByRole('button', { name: 'Descartar' }));

    expect(screen.getByRole('radio', { name: /Por clase/ })).toBeChecked();
    expect(screen.getByText('Sin cambios por aplicar')).toBeInTheDocument();
  });

  it('blocksReviewWhenClassHourMinutesAreOutOfRange', async () => {
    mockRegime({ regime: 'PER_CLASS', classHourMinutes: null });
    const user = userEvent.setup();
    renderCard();

    await switchToPerHour(user, '300');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    expect(screen.getByText('La hora cátedra tiene que durar entre 1 y 240 minutos.')).toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Qué cambia' })).not.toBeInTheDocument();
  });

  it('showsSaveErrorAndStaysOnConfirmStep', async () => {
    mockRegime({ regime: 'PER_CLASS', classHourMinutes: null });
    recordPuts(() => HttpResponse.json(errorBody('INVALID_CLASS_HOUR_MINUTES'), { status: 422 }));
    const user = userEvent.setup();
    renderCard();

    await switchToPerHour(user, '45');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await user.click(await screen.findByRole('button', { name: 'Confirmar y guardar' }));

    expect(await screen.findByText('No pudimos guardar el régimen')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Confirmar y guardar' })).toBeInTheDocument();
  });

  it('nonDirectorSeesCurrentRegimeReadOnly', async () => {
    mockRegime({ regime: 'PER_HOUR', classHourMinutes: 40 });
    renderCard(false);

    expect(await screen.findByText('Por hora cátedra (hora cátedra de 40 min)')).toBeInTheDocument();
    expect(screen.getByText('Solo lectura.')).toBeInTheDocument();
    expect(screen.queryByRole('radio')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Revisar cambios' })).not.toBeInTheDocument();
  });

  it('showsNoAccessWhenTheServerAnswersForbidden', async () => {
    server.use(http.get(REGIME_URL, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderCard(false);

    expect(await screen.findByText(/No tenés permiso para ver el régimen de asistencia de esta carrera/)).toBeInTheDocument();
    expect(screen.queryByRole('radio')).not.toBeInTheDocument();
  });

  it('offersRetryWhenTheRegimeFailsToLoad', async () => {
    server.use(http.get(REGIME_URL, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderCard();

    expect(await screen.findByText('No pudimos cargar el régimen de asistencia')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });
});
