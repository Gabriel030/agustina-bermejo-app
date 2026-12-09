import { afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { toast } from '@/components/ui/toast-store';
import { Route, Routes } from 'react-router-dom';
import { PreceptorCoverage } from '@/features/academic-structure/pages/PreceptorCoverage';
import { restoreViewport } from '@/test/compactViewport';
import { errorBody } from '@/test/fixtures/errors';
import { isoDaysFromToday, replacementCoverageFromRequest } from '@/test/fixtures/preceptorReplacement';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';

const API = 'http://localhost:8080';
const CREATE_PATH = `${API}/preceptor-coverages`;

function renderScreen() {
  return renderWithProviders(
    <Routes>
      <Route path="/:role/preceptores" element={<PreceptorCoverage />} />
    </Routes>,
    { route: '/director/preceptores' },
  );
}

async function openCreateDialog(user) {
  await user.click(await screen.findByRole('tab', { name: 'Licencias y reemplazos' }));
  await user.click(await screen.findByRole('button', { name: 'Nuevo reemplazo' }));
  return screen.findByRole('dialog', { name: 'Nuevo reemplazo' });
}

function captureCreate({ status = 201, code } = {}) {
  const requests = [];
  server.use(
    http.post(CREATE_PATH, async ({ request }) => {
      const payload = await request.json();
      requests.push(payload);
      if (status !== 201) return HttpResponse.json(errorBody(code), { status });
      return HttpResponse.json(replacementCoverageFromRequest(payload), { status: 201 });
    }),
  );
  return requests;
}

async function fillReplacement(user, dialog, {
  holder = 'Marcela Quiroga · activo/a',
  assignments = ['Matemática I · Comisión A'],
  replacement = 'Julián Ferreyra · activo/a',
  startsOn = isoDaysFromToday(3),
  endsOn = isoDaysFromToday(20),
} = {}) {
  await user.selectOptions(within(dialog).getByLabelText(/^Titular/), holder);
  for (const name of assignments) {
    await user.click(await within(dialog).findByRole('checkbox', { name: new RegExp(name) }));
  }
  await user.selectOptions(within(dialog).getByLabelText(/^Reemplazante/), replacement);
  await user.clear(within(dialog).getByLabelText(/^Fecha de inicio/));
  await user.type(within(dialog).getByLabelText(/^Fecha de inicio/), startsOn);
  await user.clear(within(dialog).getByLabelText(/^Fecha de fin/));
  await user.type(within(dialog).getByLabelText(/^Fecha de fin/), endsOn);
}

async function reviewAndCreate(user, dialog) {
  await user.click(within(dialog).getByRole('button', { name: 'Revisar cambios' }));
  await user.click(within(dialog).getByRole('button', { name: 'Crear reemplazo' }));
}

describe('PreceptorReplacementCreateDialog', () => {
  afterEach(() => {
    restoreViewport();
    vi.restoreAllMocks();
  });

  it('opens on the first step and says why the review is blocked', async () => {
    const user = userEvent.setup();
    renderScreen();

    const dialog = await openCreateDialog(user);

    expect(within(dialog).getByText('Paso 1 de 2 · Cambios')).toBeInTheDocument();
    const review = within(dialog).getByRole('button', { name: 'Revisar cambios' });
    expect(review).toBeDisabled();
    expect(review).toHaveAccessibleDescription('Elegí el titular.');
  });

  it('lists the holder commissions and cohorts by name once a holder is chosen', async () => {
    const user = userEvent.setup();
    renderScreen();
    const dialog = await openCreateDialog(user);

    await user.selectOptions(within(dialog).getByLabelText(/^Titular/), 'Marcela Quiroga · activo/a');

    const group = await within(dialog).findByRole('group', { name: /Comisiones del titular/ });
    expect(within(group).getByText('Matemática I · Comisión A')).toBeInTheDocument();
    expect(within(group).getByText('Taller de lectura · Turno tarde')).toBeInTheDocument();
    expect(within(group).getByText('Cohorte 2026 · Tecnicatura')).toBeInTheDocument();
  });

  it('creates the replacement after reviewing the changes side by side', async () => {
    const requests = captureCreate();
    const success = vi.spyOn(toast, 'success');
    const user = userEvent.setup();
    renderScreen();
    const dialog = await openCreateDialog(user);
    await fillReplacement(user, dialog);

    await user.click(within(dialog).getByRole('button', { name: 'Revisar cambios' }));

    expect(within(dialog).getByText('Paso 2 de 2 · Confirmar')).toBeInTheDocument();
    expect(within(dialog).getByRole('group', { name: 'Comisiones' })).toHaveTextContent('Matemática I · Comisión A');
    expect(within(dialog).getByRole('group', { name: 'Quién cubre' })).toHaveTextContent('Julián Ferreyra');
    await user.click(within(dialog).getByRole('button', { name: 'Crear reemplazo' }));

    await waitFor(() => expect(requests).toHaveLength(1));
    expect(requests[0]).toEqual({
      holderPersonId: 31,
      replacementPersonId: 32,
      startsOn: isoDaysFromToday(3),
      endsOn: isoDaysFromToday(20),
      subjectSectionIds: [101],
      courseSectionIds: [],
      programCohortIds: [],
    });
    await waitFor(() => expect(screen.queryByRole('dialog', { name: 'Nuevo reemplazo' })).not.toBeInTheDocument());
    expect(success).toHaveBeenCalledWith(expect.stringContaining('Reemplazo creado. Julián Ferreyra ve las comisiones de Marcela Quiroga desde el'), expect.anything());
  });

  it('keeps the review open when the replacement already holds a commission, without a create action', async () => {
    captureCreate({ status: 409, code: 'PRECEPTOR_COVERAGE_REPLACEMENT_ALREADY_ASSIGNED' });
    const user = userEvent.setup();
    renderScreen();
    const dialog = await openCreateDialog(user);
    await fillReplacement(user, dialog);

    await reviewAndCreate(user, dialog);

    expect(await within(dialog).findByText('Julián Ferreyra ya tiene asignada una de las comisiones elegidas.')).toBeInTheDocument();
    expect(within(dialog).getByText('Paso 2 de 2 · Confirmar')).toBeInTheDocument();
    expect(within(dialog).queryByRole('button', { name: 'Crear reemplazo' })).not.toBeInTheDocument();
    expect(within(dialog).getByText('No se creó el reemplazo. Quitala de la lista o elegí otro reemplazante.')).toBeInTheDocument();
  });

  it('points the holder field at the server error when the holder is no longer active', async () => {
    captureCreate({ status: 409, code: 'PRECEPTOR_COVERAGE_HOLDER_NOT_ACTIVE' });
    const user = userEvent.setup();
    renderScreen();
    const dialog = await openCreateDialog(user);
    await fillReplacement(user, dialog);

    await reviewAndCreate(user, dialog);

    const holder = within(dialog).getByLabelText(/^Titular/);
    await waitFor(() => expect(holder).toHaveAttribute('aria-invalid', 'true'));
    expect(holder).toHaveAccessibleDescription(
      'El reemplazo temporal solo vale para titulares activos. Si el preceptor fue dado de baja, reasigná sus comisiones.',
    );
  });

  it('blocks the review and says why when the end date is before the start date', async () => {
    const user = userEvent.setup();
    renderScreen();
    const dialog = await openCreateDialog(user);

    await fillReplacement(user, dialog, { startsOn: isoDaysFromToday(10), endsOn: isoDaysFromToday(5) });

    const review = within(dialog).getByRole('button', { name: 'Revisar cambios' });
    await waitFor(() => expect(within(dialog).getByLabelText(/^Fecha de fin/)).toHaveAttribute('aria-invalid', 'true'));
    expect(review).toBeDisabled();
    expect(review).toHaveAccessibleDescription('La fecha de fin es anterior al inicio.');
  });

  it('explains the holder access and the open end date in help popovers, and marks the preceptors active', async () => {
    const user = userEvent.setup();
    renderScreen();
    const dialog = await openCreateDialog(user);

    expect(await within(within(dialog).getByLabelText(/^Titular/)).findByRole('option', { name: 'Marcela Quiroga · activo/a' })).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Ayuda de la fecha de fin' }));
    expect(await screen.findByText('Obligatoria. El reemplazo temporal no tiene tope de duración.')).toBeInTheDocument();
  });

  it('blocks the review with the reason when the holder has no commissions to replace', async () => {
    const user = userEvent.setup();
    renderScreen();
    const dialog = await openCreateDialog(user);

    await user.selectOptions(within(dialog).getByLabelText(/^Reemplazante/), 'Julián Ferreyra · activo/a');
    await user.selectOptions(within(dialog).getByLabelText(/^Titular/), 'Sofía Paredes · activo/a');

    const review = within(dialog).getByRole('button', { name: 'Revisar cambios' });
    await waitFor(() =>
      expect(review).toHaveAccessibleDescription('El titular no tiene comisiones ni cohortes asignadas.'),
    );
    expect(review).toBeDisabled();
    expect(within(dialog).getByRole('group', { name: /Comisiones del titular/ })).toHaveAccessibleDescription(
      'El titular no tiene comisiones ni cohortes asignadas.',
    );
  });
});
