import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { examBoardSettingsFixture } from '@/test/mocks/examBoardTribunalHandlers';
import { ExamBoardSettingsCard } from './ExamBoardSettingsCard';

const API = 'http://localhost:8080';

const toast = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast }));

function mockSettings(overrides) {
  server.use(http.get(`${API}/exam-board-settings`, () => HttpResponse.json(examBoardSettingsFixture({ registrationClosesDaysBefore: 3, defaultPresidentMode: 'SUBJECT_LEAD_INSTRUCTOR', ...overrides }))));
}

async function openCard() {
  const user = userEvent.setup();
  renderWithProviders(<ExamBoardSettingsCard />);
  const days = await screen.findByLabelText('Días de antelación para cerrar la inscripción');
  return { user, days };
}

describe('ExamBoardSettingsCard', () => {
  it('given saved settings, then it shows them with the save actions disabled', async () => {
    mockSettings();
    const { days } = await openCard();

    expect(days).toHaveValue('3');
    expect(screen.getByLabelText('Presidente por defecto')).toHaveValue('SUBJECT_LEAD_INSTRUCTOR');
    expect(screen.getByText('Sin cambios en mesas')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar parámetros' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Descartar cambios de mesas' })).toBeDisabled();
  });

  it('given a new number of days, then it shows the Hoy and Nuevo comparison with the difference', async () => {
    mockSettings();
    const { user, days } = await openCard();

    await user.clear(days);
    await user.type(days, '5');

    expect(screen.getByRole('group', { name: 'Días de antelación' })).toHaveTextContent('3 días');
    expect(screen.getByRole('group', { name: 'Días de antelación' })).toHaveTextContent('5 días');
    expect(screen.getByRole('group', { name: 'Días de antelación' })).toHaveTextContent('+2 días');
    expect(screen.getByText('1 cambio en mesas')).toBeInTheDocument();
  });

  it('given a value out of range, then it shows the error and blocks saving', async () => {
    mockSettings();
    const { user, days } = await openCard();

    await user.clear(days);
    await user.type(days, '61');

    expect(screen.getByText('Tiene que estar entre 0 y 60.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar parámetros' })).toBeDisabled();
  });

  it('given a non numeric value, then it asks for a whole number', async () => {
    mockSettings();
    const { user, days } = await openCard();

    await user.clear(days);
    await user.type(days, 'tres');

    expect(screen.getByText('Ingresá un número entero entre 0 y 60.')).toBeInTheDocument();
  });

  it('given changes, when saving, then the request carries days and president mode and the saved notice appears', async () => {
    mockSettings();
    let sent = null;
    server.use(
      http.put(`${API}/exam-board-settings`, async ({ request }) => {
        sent = await request.json();
        return HttpResponse.json(sent);
      }),
    );
    const { user, days } = await openCard();

    await user.clear(days);
    await user.type(days, '0');
    await user.selectOptions(screen.getByLabelText('Presidente por defecto'), 'NONE');
    await user.click(screen.getByRole('button', { name: 'Guardar parámetros' }));

    await waitFor(() => expect(sent).toEqual({ registrationClosesDaysBefore: 0, defaultPresidentMode: 'NONE' }));
    expect(await screen.findByText('Rige para las mesas que se creen desde ahora.')).toBeInTheDocument();
    expect(screen.getByText('Sin cambios en mesas')).toBeInTheDocument();
  });

  it('given changes, when discarding, then the saved values come back', async () => {
    mockSettings();
    const { user, days } = await openCard();

    await user.clear(days);
    await user.type(days, '9');
    await user.click(screen.getByRole('button', { name: 'Descartar cambios de mesas' }));

    expect(days).toHaveValue('3');
  });

  it('given the server rejects the save, then it shows the message and keeps the edits', async () => {
    mockSettings();
    server.use(http.put(`${API}/exam-board-settings`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    const { user, days } = await openCard();

    await user.clear(days);
    await user.type(days, '4');
    await user.click(screen.getByRole('button', { name: 'Guardar parámetros' }));

    expect(await screen.findByText(/No tenés permiso para hacer esto\./)).toBeInTheDocument();
    expect(days).toHaveValue('4');
  });

  it('given the settings fail to load, then it shows the load error', async () => {
    server.use(http.get(`${API}/exam-board-settings`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderWithProviders(<ExamBoardSettingsCard />);

    expect(await screen.findByText('No pudimos cargar los parámetros de mesas')).toBeInTheDocument();
  });

  it('given no configure permission, then it shows the read only notice and never asks for the settings', async () => {
    let asked = false;
    server.use(
      http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['identity.read_academic_settings'] })),
      http.get(`${API}/exam-board-settings`, () => {
        asked = true;
        return HttpResponse.json(examBoardSettingsFixture());
      }),
    );
    renderWithProviders(<ExamBoardSettingsCard />);

    expect(await screen.findByText(/hace falta el permiso de configuración de mesas/)).toBeInTheDocument();
    expect(screen.queryByLabelText('Días de antelación para cerrar la inscripción')).not.toBeInTheDocument();
    expect(asked).toBe(false);
  });
});
