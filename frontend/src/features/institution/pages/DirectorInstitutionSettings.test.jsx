import { afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { restoreViewport, useCompactViewport } from '@/test/compactViewport';
import { DirectorInstitutionSettings } from './DirectorInstitutionSettings';

const API = 'http://localhost:8080';
const URL = `${API}/institution/academic-settings`;

const toast = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast }));

const SAVED = { justificationDeadlineBusinessDays: 5, evaluationConfigDueDays: 30, announcementEmailEnabled: false, approvalPendingValidityYears: 5 };

async function openScreen() {
  server.use(http.get(URL, () => HttpResponse.json(SAVED)));
  const user = userEvent.setup();
  renderWithProviders(<DirectorInstitutionSettings />);
  const justification = await screen.findByLabelText('Plazo para justificar inasistencias');
  return { user, justification };
}

describe('DirectorInstitutionSettings', () => {
  it('shows the three settings with their ranges and no changes bar actions enabled', async () => {
    await openScreen();
    expect(screen.getByLabelText('Plazo para configurar la evaluación')).toHaveValue('30');
    expect(screen.getByText('Entre 0 y 60 · Hoy: 5')).toBeInTheDocument();
    expect(screen.getByText('Entre 1 y 120 · Hoy: 30')).toBeInTheDocument();
    expect(screen.getByText('Desactivado')).toBeInTheDocument();
    expect(screen.queryByText('Hoy: desactivado')).not.toBeInTheDocument();
    expect(screen.getByText('Cambios')).toBeInTheDocument();
    expect(screen.getByText('Confirmar')).toBeInTheDocument();
    expect(screen.getByRole('switch', { name: 'Avisos no urgentes por email' })).not.toBeChecked();
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toHaveAttribute('aria-disabled', 'true');
    expect(screen.getByRole('button', { name: 'Descartar' })).toHaveAttribute('aria-disabled', 'true');
    expect(screen.getByText('Cambiá un valor para habilitar «Revisar cambios»')).toBeInTheDocument();
  });

  it('shows the subtitle, the compact stepper and the note about the absence limit', async () => {
    await openScreen();
    expect(screen.getByText('Plazos y avisos que valen para todo el instituto.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Cambios/ })).toHaveAttribute('aria-current', 'step');
    expect(screen.getByText(/El máximo de inasistencias no se define acá/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Guardar cambios' })).not.toBeInTheDocument();
  });

  it('counts unsaved changes and discards them', async () => {
    const { user, justification } = await openScreen();
    await user.clear(justification);
    await user.type(justification, '7');
    await user.click(screen.getByRole('switch', { name: 'Avisos no urgentes por email' }));
    expect(screen.getByText('2 cambios por aplicar')).toBeInTheDocument();
    expect(screen.getAllByText('Modificado')).toHaveLength(2);
    expect(screen.getByText('Activado')).toBeInTheDocument();
    expect(screen.getByText('Hoy: desactivado')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Descartar' }));
    expect(justification).toHaveValue('5');
    expect(screen.getByRole('switch', { name: 'Avisos no urgentes por email' })).not.toBeChecked();
    expect(screen.getByText('Sin cambios por aplicar')).toBeInTheDocument();
  });

  describe('on a compact viewport', () => {
    afterEach(restoreViewport);

    it('keeps both bar buttons visible and explains why reviewing is blocked', async () => {
      useCompactViewport();
      const { user, justification } = await openScreen();
      const bar = screen.getByRole('region', { name: 'Cambios por aplicar' });
      expect(within(bar).getByText('Cambiá un valor para habilitar «Revisar cambios»')).toBeInTheDocument();
      expect(within(bar).getByRole('button', { name: 'Revisar cambios' })).toHaveAttribute('aria-disabled', 'true');

      await user.clear(justification);
      await user.type(justification, '7');
      expect(within(bar).getByText('1 cambio por aplicar')).toBeInTheDocument();
      await user.click(within(bar).getByRole('button', { name: 'Descartar' }));
      expect(justification).toHaveValue('5');
      expect(screen.getByText('Sin cambios por aplicar')).toBeInTheDocument();
    });
  });

  it('shows the range error only after typing and blocks the review without clamping the value', async () => {
    const { user, justification } = await openScreen();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    await user.clear(justification);
    await user.type(justification, '99');
    expect(screen.getByRole('alert')).toHaveTextContent('Entre 0 y 60');
    expect(justification).toHaveValue('99');
    expect(justification).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByText('Corregí 1 campo para poder revisar')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toHaveAttribute('aria-disabled', 'true');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    expect(justification).toHaveFocus();
    expect(screen.queryByText('Qué cambia')).not.toBeInTheDocument();
  });

  it('rejects empty and non integer values', async () => {
    const { user, justification } = await openScreen();
    await user.clear(justification);
    expect(screen.getByRole('alert')).toHaveTextContent('Ingresá un número');
    await user.type(justification, '2.5');
    expect(screen.getByRole('alert')).toHaveTextContent('Solo números enteros');
  });

  it('rejects zero for the evaluation deadline', async () => {
    const { user } = await openScreen();
    const evaluation = screen.getByLabelText('Plazo para configurar la evaluación');
    await user.clear(evaluation);
    await user.type(evaluation, '0');
    expect(screen.getByRole('alert')).toHaveTextContent('Entre 1 y 120');
  });

  it('reviews the diff and saves the exact payload, then confirms with a toast', async () => {
    const { user, justification } = await openScreen();
    let sent;
    server.use(
      http.put(URL, async ({ request }) => {
        sent = await request.json();
        return HttpResponse.json(sent);
      }),
      http.get(URL, () => HttpResponse.json(sent ?? SAVED)),
    );
    await user.clear(justification);
    await user.type(justification, '8');
    await user.click(screen.getByRole('switch', { name: 'Avisos no urgentes por email' }));
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    const deadline = screen.getByRole('group', { name: 'Plazo para justificar inasistencias' });
    expect(within(deadline).getByText('5 días hábiles')).toBeInTheDocument();
    expect(within(deadline).getByText('8 días hábiles')).toBeInTheDocument();
    expect(within(deadline).getByText('+3 días')).toBeInTheDocument();
    const email = screen.getByRole('group', { name: 'Avisos no urgentes por email' });
    expect(within(email).getByText('Se activa')).toBeInTheDocument();
    expect(within(screen.getByRole('group', { name: 'Plazo para configurar la evaluación' })).getByText('Sin cambios')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Confirmar y guardar' }));
    await waitFor(() => expect(toast.success).toHaveBeenCalledWith('Ajustes guardados'));
    expect(sent).toEqual({ justificationDeadlineBusinessDays: 8, evaluationConfigDueDays: 30, announcementEmailEnabled: true, approvalPendingValidityYears: 5 });
    expect(await screen.findByText('Sin cambios por aplicar')).toBeInTheDocument();
    expect(screen.getByLabelText('Plazo para justificar inasistencias')).toHaveValue('8');
    expect(screen.getByLabelText('Plazo para justificar inasistencias')).toHaveFocus();
  });

  it('goes back from the confirmation keeping the draft', async () => {
    const { user, justification } = await openScreen();
    await user.clear(justification);
    await user.type(justification, '9');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await user.click(screen.getByRole('button', { name: 'Volver' }));
    expect(screen.getByLabelText('Plazo para justificar inasistencias')).toHaveValue('9');
  });

  it('keeps the draft and reports the failure when saving fails', async () => {
    const { user, justification } = await openScreen();
    server.use(http.put(URL, () => new HttpResponse(null, { status: 500 })));
    await user.clear(justification);
    await user.type(justification, '8');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await user.click(screen.getByRole('button', { name: 'Confirmar y guardar' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Tus cambios siguen acá');
    expect(screen.getByRole('button', { name: 'Confirmar y guardar' })).toBeEnabled();
    await user.click(screen.getByRole('button', { name: 'Volver' }));
    expect(screen.getByLabelText('Plazo para justificar inasistencias')).toHaveValue('8');
    expect(screen.queryByText(/Tus cambios siguen acá/)).not.toBeInTheDocument();
    expect(screen.getByLabelText('Plazo para justificar inasistencias')).toHaveFocus();
    expect(toast.error).not.toHaveBeenCalled();
  });

  it('shows an error state and retries the load', async () => {
    let calls = 0;
    server.use(
      http.get(URL, () => {
        calls += 1;
        return calls === 1 ? new HttpResponse(null, { status: 500 }) : HttpResponse.json(SAVED);
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorInstitutionSettings />);
    await user.click(await screen.findByRole('button', { name: 'Reintentar' }));
    expect(await screen.findByLabelText('Plazo para justificar inasistencias')).toHaveValue('5');
  });

  it('shows the stepper from the start and marks the confirmation step when reviewing', async () => {
    const { user, justification } = await openScreen();
    expect(screen.getByRole('button', { name: 'Cambios' })).toHaveAttribute('aria-current', 'step');
    await user.clear(justification);
    await user.type(justification, '6');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    expect(screen.getByRole('button', { name: 'Confirmar' })).toHaveAttribute('aria-current', 'step');
    expect(screen.getByText('1 ajuste cambia')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Qué cambia' })).toHaveFocus();
  });

  it('asks before leaving through a link while there are unsaved changes', async () => {
    server.use(http.get(URL, () => HttpResponse.json(SAVED)));
    const user = userEvent.setup();
    renderWithProviders(
      <>
        <a href="/director/inicio">Inicio</a>
        <DirectorInstitutionSettings />
      </>,
    );
    const justification = await screen.findByLabelText('Plazo para justificar inasistencias');
    await user.clear(justification);
    await user.type(justification, '6');
    await user.click(screen.getByRole('link', { name: 'Inicio' }));
    const dialog = await screen.findByRole('alertdialog', { name: '¿Salir sin guardar?' });
    expect(within(dialog).getByText(/1 cambio sin guardar/)).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Cancelar' }));
    expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
    expect(justification).toHaveValue('6');
  });

  it('shows a no permission state when the load is forbidden', async () => {
    server.use(http.get(URL, () => new HttpResponse(null, { status: 403 })));
    renderWithProviders(<DirectorInstitutionSettings />);
    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Reintentar' })).not.toBeInTheDocument();
  });

  it('announces the unsaved changes count in a polite live region', async () => {
    const { user, justification } = await openScreen();
    const summary = screen.getByText('Sin cambios por aplicar').closest('[aria-live="polite"]');
    expect(summary).not.toBeNull();
    await user.clear(justification);
    await user.type(justification, '6');
    expect(summary).toHaveTextContent('1 cambio por aplicar');
  });

  it('does not ask to leave after saving successfully', async () => {
    server.use(http.get(URL, () => HttpResponse.json(SAVED)));
    const user = userEvent.setup();
    renderWithProviders(
      <>
        <a href="/director/inicio">Inicio</a>
        <DirectorInstitutionSettings />
      </>,
    );
    const justification = await screen.findByLabelText('Plazo para justificar inasistencias');
    server.use(
      http.put(URL, async ({ request }) => HttpResponse.json(await request.json())),
      http.get(URL, () => HttpResponse.json({ ...SAVED, justificationDeadlineBusinessDays: 6 })),
    );
    await user.clear(justification);
    await user.type(justification, '6');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await user.click(screen.getByRole('button', { name: 'Confirmar y guardar' }));
    await waitFor(() => expect(toast.success).toHaveBeenCalledWith('Ajustes guardados'));
    await waitFor(() => expect(screen.getByLabelText('Plazo para justificar inasistencias')).toHaveFocus());
    await user.click(screen.getByRole('link', { name: 'Inicio' }));
    expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
  });

  it('shows the grade rounding card with the rounding in force', async () => {
    await openScreen();

    expect(await screen.findByRole('heading', { name: 'Redondeo de notas' })).toBeInTheDocument();
    expect(await screen.findByRole('group', { name: 'Nota final de cursada' })).toBeInTheDocument();
    expect(screen.getByText('Sin configurar')).toBeInTheDocument();
  });
});
