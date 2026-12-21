import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { errorBody } from '@/test/fixtures/errors';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ReinstatementLimitCard } from './ReinstatementLimitCard';

const API = 'http://localhost:8080';
const toastMock = vi.hoisted(() => ({ success: vi.fn(), warning: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', () => ({ toast: toastMock }));

let saved;
let putStatus;

function mockSettings(settings) {
  saved = [];
  putStatus = 200;
  server.use(
    http.get(`${API}/attendance/reinstatement-settings`, () => HttpResponse.json(settings)),
    http.put(`${API}/attendance/reinstatement-settings`, async ({ request }) => {
      const body = await request.json();
      saved.push(body);
      if (putStatus !== 200) return HttpResponse.json(errorBody('ERROR'), { status: putStatus });
      return HttpResponse.json({ enabled: true, maxPerStudentAndCycle: body.maxPerStudentAndCycle });
    }),
  );
}

beforeEach(() => vi.clearAllMocks());

describe('ReinstatementLimitCard', () => {
  it('explains that reinstatement is disabled until the cap is set and offers no default value', async () => {
    mockSettings({ enabled: false });
    renderWithProviders(<ReinstatementLimitCard />);

    expect(await screen.findByText('Reincorporación deshabilitada')).toBeInTheDocument();
    expect(screen.getByLabelText('Tope por alumno y ciclo')).toBeDisabled();
    expect(screen.getByLabelText('Tope por alumno y ciclo')).toHaveValue('');
    expect(screen.queryByRole('button', { name: 'Revisar cambios' })).not.toBeInTheDocument();
  });

  it('enables reinstatement in two steps showing today, new and difference', async () => {
    mockSettings({ enabled: false });
    renderWithProviders(<ReinstatementLimitCard />);

    await userEvent.click(await screen.findByRole('switch', { name: 'Permitir reincorporaciones' }));
    await userEvent.type(screen.getByLabelText('Tope por alumno y ciclo'), '2');
    await userEvent.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    const dialog = await screen.findByRole('alertdialog');
    expect(within(dialog).getByText('Deshabilitadas')).toBeInTheDocument();
    expect(within(dialog).getByText('Sin fijar')).toBeInTheDocument();
    expect(saved).toEqual([]);

    await userEvent.click(within(dialog).getByRole('button', { name: 'Aplicar tope' }));

    await waitFor(() => expect(saved).toEqual([{ maxPerStudentAndCycle: 2 }]));
    expect(toastMock.success).toHaveBeenCalledWith('Tope de reincorporaciones guardado');
  });

  it('rejects a cap that is not an integer of at least 1', async () => {
    mockSettings({ enabled: false });
    renderWithProviders(<ReinstatementLimitCard />);

    await userEvent.click(await screen.findByRole('switch', { name: 'Permitir reincorporaciones' }));
    await userEvent.type(screen.getByLabelText('Tope por alumno y ciclo'), '0');
    await userEvent.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    expect(await screen.findByText('Ingresá un número entero de 1 o más.')).toBeInTheDocument();
    expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
  });

  it('shows the difference when an enabled cap changes and lets the director discard', async () => {
    mockSettings({ enabled: true, maxPerStudentAndCycle: 1 });
    renderWithProviders(<ReinstatementLimitCard />);

    const input = await screen.findByLabelText('Tope por alumno y ciclo');
    expect(input).toHaveValue('1');
    expect(screen.queryByRole('button', { name: 'Descartar' })).not.toBeInTheDocument();

    await userEvent.clear(input);
    await userEvent.type(input, '3');
    await userEvent.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    expect(await screen.findByText('+2')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Cancelar' }));

    await userEvent.click(screen.getByRole('button', { name: 'Descartar' }));
    expect(screen.getByLabelText('Tope por alumno y ciclo')).toHaveValue('1');
  });

  it('keeps the draft and shows an error when the save fails', async () => {
    mockSettings({ enabled: false });
    renderWithProviders(<ReinstatementLimitCard />);
    putStatus = 500;

    await userEvent.click(await screen.findByRole('switch', { name: 'Permitir reincorporaciones' }));
    await userEvent.type(screen.getByLabelText('Tope por alumno y ciclo'), '2');
    await userEvent.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await userEvent.click(await screen.findByRole('button', { name: 'Aplicar tope' }));

    expect(await screen.findByText('No pudimos guardar el tope')).toBeInTheDocument();
    expect(screen.getByLabelText('Tope por alumno y ciclo')).toHaveValue('2');
  });
});
