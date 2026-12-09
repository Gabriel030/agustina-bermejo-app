import { afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { toast } from '@/components/ui/toast-store';
import { Route, Routes } from 'react-router-dom';
import { PreceptorCoverage } from '@/features/academic-structure/pages/PreceptorCoverage';
import { axe } from '@/test/axe';
import { restoreViewport } from '@/test/compactViewport';
import { errorBody } from '@/test/fixtures/errors';
import { REPLACEMENT_COVERAGES } from '@/test/fixtures/preceptorReplacement';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';

const API = 'http://localhost:8080';
const LIST_PATH = `${API}/preceptor-coverages`;

function renderScreen() {
  return renderWithProviders(
    <Routes>
      <Route path="/:role/preceptores" element={<PreceptorCoverage />} />
    </Routes>,
    { route: '/director/preceptores' },
  );
}

async function openReplacementsTab(user) {
  await user.click(screen.getByRole('tab', { name: 'Licencias y reemplazos' }));
}

function captureActions(path, { status = 200, body = null } = {}) {
  const requests = [];
  server.use(
    http.post(`${API}/preceptor-coverages/:id/${path}`, ({ params }) => {
      requests.push(Number(params.id));
      if (status !== 200) return HttpResponse.json(body, { status });
      return HttpResponse.json({ ...REPLACEMENT_COVERAGES[0], id: Number(params.id), phase: path === 'end' ? 'ENDED_EARLY' : 'CANCELLED' });
    }),
  );
  return requests;
}

function dialog() {
  return screen.getByRole('alertdialog');
}

describe('PreceptorReplacementsPanel', () => {
  afterEach(() => {
    restoreViewport();
    vi.restoreAllMocks();
  });

  it('shows the current replacements by default, with the count of each phase', async () => {
    const user = userEvent.setup();
    renderScreen();
    await openReplacementsTab(user);

    expect(await screen.findByText('Jorge Luna')).toBeInTheDocument();
    expect(screen.queryByText('Verónica Campos')).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Vigentes/ })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByRole('button', { name: /Próximos/ })).toHaveAttribute('aria-pressed', 'false');
    expect(screen.getByRole('button', { name: /Vigentes/ })).toHaveTextContent('1');
  });

  it('filters the upcoming replacements when the chip is pressed', async () => {
    const user = userEvent.setup();
    renderScreen();
    await openReplacementsTab(user);
    await user.click(screen.getByRole('button', { name: /Próximos/ }));

    expect(await screen.findByText('Verónica Campos')).toBeInTheDocument();
    expect(screen.queryByText('Jorge Luna')).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Próximos/ })).toHaveAttribute('aria-pressed', 'true');
  });

  it('shows expired and finished replacements with their status text', async () => {
    const user = userEvent.setup();
    renderScreen();
    await openReplacementsTab(user);
    await user.click(screen.getByRole('button', { name: /Vencidos o finalizados/ }));

    expect(await screen.findByText('Tomás Rivas')).toBeInTheDocument();
    expect(screen.getByText('Vencido')).toBeInTheDocument();
    expect(screen.getByText('Finalizado el 20/11/2026')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Finalizar' })).not.toBeInTheDocument();
  });

  it('shows the empty state when the chosen phase has no replacements', async () => {
    server.use(http.get(LIST_PATH, () => HttpResponse.json([REPLACEMENT_COVERAGES[0]])));
    const user = userEvent.setup();
    renderScreen();
    await openReplacementsTab(user);
    await user.click(screen.getByRole('button', { name: /Próximos/ }));

    expect(await screen.findByText('No hay reemplazos próximos')).toBeInTheDocument();
  });

  it('tells how many of all the replacements the chosen filter shows', async () => {
    const user = userEvent.setup();
    renderScreen();
    await openReplacementsTab(user);

    expect(await screen.findByText(`Mostrando 1 de ${REPLACEMENT_COVERAGES.length}`)).toBeInTheDocument();
  });

  it('shows a skeleton with the loading text while the replacements load', async () => {
    server.use(http.get(LIST_PATH, () => new Promise(() => {})));
    const user = userEvent.setup();
    renderScreen();
    await openReplacementsTab(user);

    expect(await screen.findByRole('status', { name: 'Cargando reemplazos' })).toHaveTextContent('Cargando reemplazos…');
    expect(document.querySelectorAll('.skeleton-shimmer').length).toBeGreaterThan(0);
  });

  it('ends a current replacement after confirming it, and tells the result with a toast', async () => {
    const requests = captureActions('end');
    const success = vi.spyOn(toast, 'success');
    const user = userEvent.setup();
    renderScreen();
    await openReplacementsTab(user);
    await user.click(await screen.findByRole('button', { name: 'Finalizar' }));

    expect(dialog()).toHaveTextContent('Lucía Benítez deja de ver las comisiones de Jorge Luna desde hoy');
    await user.click(within(dialog()).getByRole('button', { name: 'Finalizar reemplazo' }));

    await waitFor(() => expect(requests).toEqual([1]));
    await waitFor(() =>
      expect(success).toHaveBeenCalledWith(
        'Reemplazo finalizado. Lucía Benítez deja de ver las comisiones de Jorge Luna.',
        expect.objectContaining({ cancel: expect.objectContaining({ label: 'Cerrar' }) }),
      ),
    );
    expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
  });

  it('keeps the dialog open with an error and retries the same replacement', async () => {
    let attempts = 0;
    server.use(
      http.post(`${API}/preceptor-coverages/:id/end`, () => {
        attempts += 1;
        if (attempts === 1) return HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 });
        return HttpResponse.json({ ...REPLACEMENT_COVERAGES[0], phase: 'ENDED_EARLY' });
      }),
    );
    const user = userEvent.setup();
    renderScreen();
    await openReplacementsTab(user);
    await user.click(await screen.findByRole('button', { name: 'Finalizar' }));
    await user.click(within(dialog()).getByRole('button', { name: 'Finalizar reemplazo' }));

    expect(await within(dialog()).findByRole('alert')).toHaveTextContent('No pudimos finalizar el reemplazo');
    await user.click(within(dialog()).getByRole('button', { name: 'Reintentar' }));

    await waitFor(() => expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument());
    expect(attempts).toBe(2);
  });

  it('blocks the confirmation when the replacement was already finished on the server', async () => {
    server.use(
      http.post(`${API}/preceptor-coverages/:id/end`, () =>
        HttpResponse.json(errorBody('PRECEPTOR_COVERAGE_NOT_ENDABLE'), { status: 409 }),
      ),
    );
    const user = userEvent.setup();
    renderScreen();
    await openReplacementsTab(user);
    await user.click(await screen.findByRole('button', { name: 'Finalizar' }));
    await user.click(within(dialog()).getByRole('button', { name: 'Finalizar reemplazo' }));

    expect(await within(dialog()).findByText('Este reemplazo ya fue finalizado')).toBeInTheDocument();
    expect(within(dialog()).queryByRole('button', { name: 'Finalizar reemplazo' })).not.toBeInTheDocument();
    expect(within(dialog()).getByRole('button', { name: 'Cerrar' })).toBeInTheDocument();
  });

  it('cancels an upcoming replacement from the upcoming filter', async () => {
    const requests = captureActions('cancel');
    const user = userEvent.setup();
    renderScreen();
    await openReplacementsTab(user);
    await user.click(screen.getByRole('button', { name: /Próximos/ }));
    await user.click(await screen.findByRole('button', { name: 'Cancelar reemplazo' }));

    expect(dialog()).toHaveTextContent('Ricardo Ortiz no va a ver las comisiones de Verónica Campos');
    await user.click(within(dialog()).getByRole('button', { name: 'Cancelar reemplazo' }));

    await waitFor(() => expect(requests).toEqual([2]));
  });

  it('shows the access denied state when the replacements list is forbidden', async () => {
    server.use(http.get(LIST_PATH, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    const user = userEvent.setup();
    renderScreen();
    await openReplacementsTab(user);

    expect(await screen.findByText('No tenés permiso para esta pantalla')).toBeInTheDocument();
  });

  it('shows a load error with retry when the replacements list fails', async () => {
    server.use(http.get(LIST_PATH, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    const user = userEvent.setup();
    renderScreen();
    await openReplacementsTab(user);

    expect(await screen.findByText('No pudimos cargar los reemplazos')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('has no basic accessibility violations on the replacements tab', async () => {
    const user = userEvent.setup();
    const { container } = renderScreen();
    await openReplacementsTab(user);
    await screen.findByText('Jorge Luna');

    expect(await axe(container)).toHaveNoViolations();
  });
});
