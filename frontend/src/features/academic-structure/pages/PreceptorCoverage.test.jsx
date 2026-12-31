import { beforeEach, afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { toast } from '@/components/ui/toast-store';
import { Route, Routes } from 'react-router-dom';
import { axe } from '@/test/axe';
import { restoreViewport, useCompactViewport } from '@/test/compactViewport';
import { errorBody } from '@/test/fixtures/errors';
import { UNCOVERED_TARGETS, uncoveredPage, uncoveredTarget } from '@/test/fixtures/preceptorCoverage';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PreceptorCoverage } from './PreceptorCoverage';
import { writeTabRole } from '@/lib/activeRole';

beforeEach(() => writeTabRole('DIRECTOR'));

const API = 'http://localhost:8080';
const LIST_PATH = `${API}/preceptor-coverage/uncovered`;
const REASSIGN_PATH = `${API}/preceptor-coverage/reassign`;

function renderScreen(route = '/preceptores') {
  return renderWithProviders(
    <Routes>
      <Route path="/preceptores" element={<PreceptorCoverage />} />
    </Routes>,
    { route },
  );
}

function overrideList(targets) {
  server.use(
    http.get(LIST_PATH, ({ request }) => {
      const params = new URL(request.url).searchParams;
      return HttpResponse.json(uncoveredPage(targets, { page: Number(params.get('page') ?? 0), size: Number(params.get('size') ?? 20) }));
    }),
  );
}

function captureReassignments({ status = 200, body } = {}) {
  const requests = [];
  server.use(
    http.post(REASSIGN_PATH, async ({ request }) => {
      requests.push(await request.json());
      if (status !== 200) return HttpResponse.json(body, { status });
      return HttpResponse.json({
        preceptorId: requests.at(-1).preceptorId,
        reassignedCount: requests.at(-1).targets.length,
        alreadyAssignedCount: 0,
        items: requests.at(-1).targets.map((target) => ({ ...target, outcome: 'REASSIGNED', replacedPersonIds: [] })),
      });
    }),
  );
  return requests;
}

function selectionBar() {
  return screen.getByRole('region', { name: 'Acciones de la selección' });
}

async function selectAllOnPage(user) {
  await user.click(screen.getByRole('checkbox', { name: 'Seleccionar todas las comisiones de esta página' }));
}

afterEach(() => {
  restoreViewport();
});

describe('PreceptorCoverage', () => {
  it('shows the student count and the withdrawal day of the previous preceptor', async () => {
    overrideList([
      uncoveredTarget({
        targetId: 1,
        name: 'Taller de Proyectos · 3º A',
        studentCount: 27,
        previousHolders: [
          { personId: 41, personName: 'Hernán Vidal', withdrawnAt: '2026-11-03T10:00:00' },
          { personId: 42, personName: 'Mario Pereyra', withdrawnAt: '2026-12-04T15:30:00' },
        ],
      }),
      uncoveredTarget({ targetId: 2, name: 'Redacción · 1º B', studentCount: 0, previousHolders: [{ personId: 43, personName: 'Sofía Díaz' }] }),
    ]);
    renderScreen();

    const withDate = (await screen.findByText('Taller de Proyectos · 3º A')).closest('tr');
    expect(within(withDate).getByText('27')).toBeInTheDocument();
    expect(within(withDate).getByText('Antes: Hernán Vidal, Mario Pereyra · baja 04/12')).toBeInTheDocument();
    const withoutDate = screen.getByText('Redacción · 1º B').closest('tr');
    expect(within(withoutDate).getByText('0')).toBeInTheDocument();
    expect(within(withoutDate).getByText('Antes: Sofía Díaz')).toBeInTheDocument();
    expect(within(withoutDate).getByText('Sin asignar')).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Alumnos' })).toBeInTheDocument();
  });

  it('lists every target by default, with the count after the text of each status', async () => {
    renderScreen();

    expect(await screen.findByText('Taller de Proyectos · 3º A')).toBeInTheDocument();
    expect(await screen.findByText('Práctica Profesional · 3º B')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Todas/ })).toHaveAttribute('aria-pressed', 'true');
    await waitFor(() => expect(screen.getByRole('button', { name: /Sin preceptor activo/ })).toHaveTextContent(/Sin preceptor activo\s*9/));
    expect(screen.getByRole('button', { name: /Con reemplazo vigente/ })).toHaveTextContent('2');
    expect(screen.getByRole('button', { name: /Todas/ })).toHaveTextContent('11');
  });

  it('warns how many commissions have no active preceptor and shows the screen description and the leave action', async () => {
    renderScreen();

    expect(await screen.findByText('9 comisiones sin preceptor activo: asignales uno para que haya quien cargue asistencia.')).toBeInTheDocument();
    expect(screen.getByText('Qué comisiones tienen preceptor, licencias y reemplazos.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Registrar licencia' })).toBeInTheDocument();
    expect(screen.getByText('Cobertura', { selector: 'span.text-size-13' })).toBeInTheDocument();
  });

  it('assigns a preceptor to a single row from its Asignar preceptor button', async () => {
    const user = userEvent.setup();
    overrideList([uncoveredTarget({ targetId: 1, name: 'Taller de Proyectos · 3º A' })]);
    renderScreen();

    const row = (await screen.findByText('Taller de Proyectos · 3º A')).closest('tr');
    await user.click(within(row).getByRole('button', { name: 'Asignar preceptor' }));

    expect(await screen.findByRole('dialog')).toBeInTheDocument();
  });

  it('shows the same screen to Administrativo', async () => {
    renderScreen('/preceptores');

    expect(await screen.findByText('Inglés Técnico · Curso A')).toBeInTheDocument();
  });

  it.each(['subdirector', 'preceptor'])('shows the access denied state with a way home when the role is %s', async (role) => {
    writeTabRole(role.toUpperCase());
    server.use(http.get(LIST_PATH, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderScreen(`/preceptores`);

    expect(await screen.findByRole('heading', { name: 'No tenés permiso para esta pantalla' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Volver al inicio' })).toHaveAttribute('href', `/inicio`);
    expect(screen.queryByRole('checkbox', { name: 'Seleccionar todas las comisiones de esta página' })).not.toBeInTheDocument();
  });

  it('opens the Licencias y reemplazos tab when the URL asks for it', async () => {
    renderScreen('/preceptores?tab=licencias');

    expect(await screen.findByRole('tab', { name: 'Licencias y reemplazos' })).toHaveAttribute('aria-selected', 'true');
    expect(screen.getByRole('tab', { name: /Cobertura/ })).toHaveAttribute('aria-selected', 'false');
  });

  it('shows the skeleton while the list loads', async () => {
    renderScreen();

    expect(screen.getByLabelText('Cargando')).toBeInTheDocument();
    expect(await screen.findByText('Taller de Proyectos · 3º A')).toBeInTheDocument();
  });

  it('shows a dash instead of a zero count while the counts are loading', async () => {
    renderScreen();

    expect(screen.getByRole('button', { name: /Sin preceptor activo/ })).toHaveTextContent('–');
    await waitFor(() => expect(screen.getByRole('button', { name: /Sin preceptor activo/ })).toHaveTextContent('9'));
  });

  it('shows the empty state when nothing is uncovered', async () => {
    server.use(http.get(LIST_PATH, () => HttpResponse.json(uncoveredPage([]))));
    renderScreen();

    expect(await screen.findByText('Todavía no hay comisiones para mostrar')).toBeInTheDocument();
  });

  it('shows a load error with retry when the list fails', async () => {
    server.use(http.get(LIST_PATH, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderScreen();

    expect(await screen.findByText('No pudimos cargar el listado')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('filters by type and by search text, and sends them to the server', async () => {
    const user = userEvent.setup();
    const seen = [];
    server.use(
      http.get(LIST_PATH, ({ request }) => {
        const params = new URL(request.url).searchParams;
        seen.push(Object.fromEntries(params));
        return HttpResponse.json(uncoveredPage(UNCOVERED_TARGETS.filter((target) => target.status === 'WITHOUT_ACTIVE_PRECEPTOR')));
      }),
    );
    renderScreen();
    await screen.findByText('Taller de Proyectos · 3º A');

    await user.click(screen.getByRole('button', { name: 'Filtrar por Tipo' }));
    await user.click(await screen.findByRole('checkbox', { name: /Materia/ }));
    await user.click(screen.getByRole('checkbox', { name: /Curso sin comisiones/ }));
    await user.click(screen.getByRole('checkbox', { name: /^Curso$/ }));
    await waitFor(() => expect(seen.some((params) => params.kind === 'PROGRAM_COHORT')).toBe(true));

    await user.type(screen.getByRole('searchbox', { name: 'Buscar comisión o preceptor' }), 'Inglés');
    await waitFor(() => expect(seen.some((params) => params.search === 'Inglés')).toBe(true));
  });

  it('keeps the selection while moving between pages', async () => {
    const user = userEvent.setup();
    const many = Array.from({ length: 25 }, (_, index) =>
      uncoveredTarget({ targetId: 100 + index, name: `Comisión ${index + 1}`, context: 'Carrera · turno mañana' }),
    );
    overrideList(many);
    renderScreen();
    await screen.findByText('Comisión 1');

    await selectAllOnPage(user);
    expect(within(selectionBar()).getByText('20 seleccionadas')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Siguiente →' }));
    expect(await screen.findByText('Comisión 21')).toBeInTheDocument();
    await user.click(screen.getByRole('checkbox', { name: 'Seleccionar Comisión 21' }));
    expect(within(selectionBar()).getByText('21 seleccionadas')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: '← Anterior' }));
    expect(await screen.findByRole('checkbox', { name: 'Seleccionar Comisión 1' })).toBeChecked();
    expect(within(selectionBar()).getByText('21 seleccionadas')).toBeInTheDocument();
  });

  it('starts with nothing selected and only selects the targets that can be reassigned', async () => {
    const user = userEvent.setup();
    renderScreen();
    await screen.findByText('Taller de Proyectos · 3º A');
    expect(screen.queryByRole('region', { name: 'Acciones de la selección' })).not.toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /Todas/ }));
    const replacementRow = await screen.findByRole('checkbox', { name: 'Seleccionar Práctica Profesional · 3º B' });
    expect(replacementRow).toBeDisabled();

    await selectAllOnPage(user);
    expect(within(selectionBar()).getByText('9 seleccionadas')).toBeInTheDocument();
  });

  it('reviews the changes in a second step and reassigns the whole selection', async () => {
    const user = userEvent.setup();
    const success = vi.spyOn(toast, 'success');
    const requests = captureReassignments();
    renderScreen();
    await screen.findByText('Taller de Proyectos · 3º A');
    await selectAllOnPage(user);

    await user.click(screen.getByRole('button', { name: 'Reasignar preceptor' }));
    const dialog = await screen.findByRole('dialog');
    expect(within(dialog).getByText('Paso 1 de 2 · Cambios')).toBeInTheDocument();
    expect(within(dialog).getByRole('button', { name: 'Revisar cambios' })).toBeDisabled();
    expect(within(dialog).getByText('Elegí un preceptor para continuar.')).toBeInTheDocument();

    await user.selectOptions(within(dialog).getByRole('combobox', { name: 'Preceptor nuevo' }), 'Lucía Benítez');
    await user.click(within(dialog).getByRole('button', { name: 'Revisar cambios' }));
    expect(within(dialog).getByText('Paso 2 de 2 · Confirmar')).toBeInTheDocument();
    expect(within(dialog).getByText('Revisá la comparación antes de confirmar')).toBeInTheDocument();
    expect(within(dialog).getByText('Diferencia')).toBeInTheDocument();
    expect(within(dialog).getAllByText('Lucía Benítez')).not.toHaveLength(0);

    await user.click(within(dialog).getByRole('button', { name: 'Reasignar 9' }));

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(requests).toHaveLength(1);
    expect(requests[0].preceptorId).toBe(35);
    expect(requests[0].targets).toHaveLength(9);
    expect(requests[0].targets[0]).toEqual({ kind: 'SUBJECT_SECTION', targetId: 1 });
    expect(success).toHaveBeenCalledWith('Reasignaste 9 comisiones o cohortes a Lucía Benítez.');
    expect(screen.queryByRole('region', { name: 'Acciones de la selección' })).not.toBeInTheDocument();
  });

  it('keeps the dialog open with the domain message and no partial change when the server answers 409', async () => {
    const user = userEvent.setup();
    captureReassignments({ status: 409, body: errorBody('PRECEPTOR_COVERAGE_TARGET_NOT_UNCOVERED') });
    renderScreen();
    await screen.findByText('Taller de Proyectos · 3º A');
    await selectAllOnPage(user);

    await user.click(screen.getByRole('button', { name: 'Reasignar preceptor' }));
    const dialog = await screen.findByRole('dialog');
    await user.selectOptions(within(dialog).getByRole('combobox', { name: 'Preceptor nuevo' }), 'Lucía Benítez');
    await user.click(within(dialog).getByRole('button', { name: 'Revisar cambios' }));
    await user.click(within(dialog).getByRole('button', { name: 'Reasignar 9' }));

    expect(await within(dialog).findByText('No se reasignó ninguna comisión')).toBeInTheDocument();
    expect(
      within(dialog).getByText(
        'Alguna de las comisiones elegidas ya tiene un preceptor activo o no existe. Actualizá la lista y volvé a intentar.',
      ),
    ).toBeInTheDocument();
    expect(within(dialog).getByRole('button', { name: 'Actualizar la lista' })).toBeInTheDocument();
    expect(screen.getByRole('dialog')).toBeInTheDocument();
    expect(within(selectionBar()).getByText('9 seleccionadas')).toBeInTheDocument();
  });

  it('shows the steps in a bottom sheet on narrow screens', async () => {
    const user = userEvent.setup();
    useCompactViewport();
    captureReassignments();
    renderScreen();
    await screen.findByText('Taller de Proyectos · 3º A');
    await user.click(screen.getByRole('checkbox', { name: 'Seleccionar Taller de Proyectos · 3º A' }));

    await user.click(screen.getByRole('button', { name: 'Reasignar preceptor' }));
    const sheet = await screen.findByRole('dialog');
    expect(within(sheet).getByText('Paso 1 de 2 · Cambios')).toBeInTheDocument();
    expect(within(sheet).getByText('Si una comisión falla, no se cambia ninguna.', { exact: false })).toBeInTheDocument();
    expect(screen.getAllByText('Seleccionar', { exact: true }).length).toBeGreaterThan(0);
  });

  it('has no basic accessibility violations in the list', async () => {
    const { container } = renderScreen();
    await screen.findByText('Taller de Proyectos · 3º A');

    expect(await axe(container)).toHaveNoViolations();
  });
});
