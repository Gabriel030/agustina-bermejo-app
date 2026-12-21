import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { toast } from '@/components/ui/toast-store';
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ProgramAttendanceRegimeCard } from './ProgramAttendanceRegimeCard';

vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: { success: vi.fn(), error: vi.fn(), warning: vi.fn() } }));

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
  await user.type(screen.getByLabelText(/Duración de la hora cátedra/), minutes);
}

describe('ProgramAttendanceRegimeCard', () => {
  it('directorChangesRegimeAndConfirmsInTwoDialogSteps', async () => {
    mockRegime({ regime: 'PER_CLASS', classHourMinutes: null });
    const received = recordPuts();
    const user = userEvent.setup();
    renderCard();

    await switchToPerHour(user, '40');
    expect(screen.getByText('Cambiar el régimen recalcula las inasistencias')).toBeInTheDocument();
    expect(screen.getByText('1 cambio por aplicar')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    const changesDialog = await screen.findByRole('dialog', { name: 'Cambios del régimen' });
    const regimeRow = within(changesDialog).getByRole('group', { name: 'Régimen' });
    expect(within(regimeRow).getByText('Por clase')).toBeInTheDocument();
    expect(within(regimeRow).getByText('Por hora cátedra')).toBeInTheDocument();
    expect(within(regimeRow).getByText('Cambia')).toBeInTheDocument();
    const minutesRow = within(changesDialog).getByRole('group', { name: 'Hora cátedra (min)' });
    expect(within(minutesRow).getByText('—')).toBeInTheDocument();
    expect(within(minutesRow).getByText('40')).toBeInTheDocument();
    expect(within(minutesRow).getAllByText('Nuevo')).toHaveLength(2);
    expect(within(changesDialog).queryByRole('button', { name: 'Aplicar régimen' })).not.toBeInTheDocument();

    await user.click(within(changesDialog).getByRole('button', { name: 'Siguiente' }));

    const confirmDialog = await screen.findByRole('dialog', { name: '¿Aplicar el régimen por hora cátedra?' });
    expect(within(confirmDialog).getByText(/Se recalculan las inasistencias y el riesgo de los alumnos/)).toBeInTheDocument();
    expect(received).toHaveLength(0);

    await user.click(within(confirmDialog).getByRole('button', { name: 'Aplicar régimen' }));

    await waitFor(() => expect(toast.success).toHaveBeenCalledWith('Régimen aplicado', { description: 'Las inasistencias de la carrera se recalcularon.' }));
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(screen.getByText('Sin cambios por aplicar')).toBeInTheDocument();
    expect(received).toEqual([{ regime: 'PER_HOUR', classHourMinutes: 40 }]);
    expect(screen.getByRole('radio', { name: /Por hora cátedra/ })).toBeChecked();
  });

  it('goingBackFromConfirmStepReturnsToChangesStep', async () => {
    mockRegime({ regime: 'PER_HOUR', classHourMinutes: 40 });
    const user = userEvent.setup();
    renderCard();

    await user.click(await screen.findByRole('radio', { name: /Por clase/ }));
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    const changesDialog = await screen.findByRole('dialog', { name: 'Cambios del régimen' });
    const minutesRow = within(changesDialog).getByRole('group', { name: 'Hora cátedra (min)' });
    expect(within(minutesRow).getByText('Se quita')).toBeInTheDocument();
    await user.click(within(changesDialog).getByRole('button', { name: 'Siguiente' }));

    await user.click(await screen.findByRole('button', { name: 'Volver' }));

    expect(await screen.findByRole('dialog', { name: 'Cambios del régimen' })).toBeInTheDocument();
  });

  it('cancellingOnConfirmStepClosesTheDialogKeepsTheDraftAndSavesNothing', async () => {
    mockRegime({ regime: 'PER_CLASS', classHourMinutes: null });
    const received = recordPuts();
    const user = userEvent.setup();
    renderCard();

    await switchToPerHour(user, '45');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await user.click(await screen.findByRole('button', { name: 'Siguiente' }));
    await screen.findByRole('dialog', { name: '¿Aplicar el régimen por hora cátedra?' });

    await user.keyboard('{Escape}');

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(screen.getByRole('radio', { name: /Por hora cátedra/ })).toBeChecked();
    expect(screen.getByLabelText(/Duración de la hora cátedra/)).toHaveValue('45');
    expect(screen.getByText('1 cambio por aplicar')).toBeInTheDocument();
    expect(received).toHaveLength(0);
  });

  it('cancellingOnChangesStepClosesTheDialog', async () => {
    mockRegime({ regime: 'PER_CLASS', classHourMinutes: null });
    const user = userEvent.setup();
    renderCard();

    await switchToPerHour(user, '45');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await user.click(await screen.findByRole('button', { name: 'Cancelar' }));

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(screen.getByText('1 cambio por aplicar')).toBeInTheDocument();
  });

  it('emptyClassHourHasNoDefaultAndBlocksReview', async () => {
    mockRegime({ regime: 'PER_CLASS', classHourMinutes: null });
    const user = userEvent.setup();
    renderCard();

    await user.click(await screen.findByRole('radio', { name: /Por hora cátedra/ }));
    const input = screen.getByLabelText(/Duración de la hora cátedra/);
    expect(input).toHaveValue('');
    expect(input).toHaveAttribute('placeholder', 'Ej.: 40');
    expect(screen.getByText('Cargá la duración de la hora cátedra para poder revisar')).toBeInTheDocument();
    const reviewButton = screen.getByRole('button', { name: 'Revisar cambios' });
    expect(reviewButton).toHaveAttribute('aria-disabled', 'true');

    await user.click(reviewButton);

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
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
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('showsSaveErrorAndStaysOnConfirmStep', async () => {
    mockRegime({ regime: 'PER_CLASS', classHourMinutes: null });
    recordPuts(() => HttpResponse.json(errorBody('INVALID_CLASS_HOUR_MINUTES'), { status: 422 }));
    const user = userEvent.setup();
    renderCard();

    await switchToPerHour(user, '45');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await user.click(await screen.findByRole('button', { name: 'Siguiente' }));
    await user.click(await screen.findByRole('button', { name: 'Aplicar régimen' }));

    expect(await screen.findByText('No pudimos aplicar el régimen')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Aplicar régimen' })).toBeInTheDocument();
  });

  it('nonDirectorSeesTheSameFormDisabledWithTheCurrentOptionMarked', async () => {
    mockRegime({ regime: 'PER_HOUR', classHourMinutes: 40 });
    renderCard(false);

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
    renderCard(false);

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
