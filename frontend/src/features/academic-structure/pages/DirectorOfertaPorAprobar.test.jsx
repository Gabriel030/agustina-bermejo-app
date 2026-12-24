import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { DirectorOfertaPorAprobar } from '@/features/academic-structure/pages/DirectorOfertaPorAprobar';

const API = 'http://localhost:8080';

const cycles = [
  { id: 1, status: 'PENDING_APPROVAL', termName: '1.er cuatrimestre 2027', programId: 3, programName: 'Tecnicatura en Administración', submittedByName: 'Marina Fernández', submittedAt: '2026-11-03T10:00:00', sectionCount: 9 },
  { id: 3, status: 'PENDING_APPROVAL', termName: 'Verano 2027', courseId: 5, courseName: 'Curso de Excel Avanzado', submittedByName: 'Lucas Giménez', submittedAt: '2026-11-06T10:00:00', sectionCount: 2 },
];

function serveCycles(initial) {
  let pending = initial;
  server.use(http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json(pending)));
  return (decidedId) => {
    pending = pending.filter((cycle) => cycle.id !== decidedId);
  };
}

describe('DirectorOfertaPorAprobar', () => {
  it('lists the pending cycles asking only for PENDING_APPROVAL', async () => {
    let requestedStatus = null;
    server.use(
      http.get(`${API}/academic-offering-cycles`, ({ request }) => {
        requestedStatus = new URL(request.url).searchParams.get('status');
        return HttpResponse.json(cycles);
      }),
    );
    renderWithProviders(<DirectorOfertaPorAprobar />);

    expect(await screen.findByText('Tecnicatura en Administración')).toBeInTheDocument();
    expect(screen.getByText('Curso de Excel Avanzado')).toBeInTheDocument();
    expect(screen.getByText('Marina Fernández')).toBeInTheDocument();
    expect(screen.getByText('Curso')).toBeInTheDocument();
    expect(requestedStatus).toBe('PENDING_APPROVAL');
  });

  it('shows an empty state when nothing is pending', async () => {
    server.use(http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json([])));
    renderWithProviders(<DirectorOfertaPorAprobar />);

    expect(await screen.findByText('No hay ciclos esperando tu decisión')).toBeInTheDocument();
  });

  it('shows a retryable error when the list fails', async () => {
    server.use(http.get(`${API}/academic-offering-cycles`, () => new HttpResponse(null, { status: 500 })));
    renderWithProviders(<DirectorOfertaPorAprobar />);

    expect(await screen.findByText('No pudimos cargar la oferta por aprobar.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('approves a cycle from its row after confirming, and the row leaves the list', async () => {
    const decide = serveCycles(cycles);
    let approvedPath = null;
    server.use(
      http.post(`${API}/academic-offering-cycles/:id/approve`, ({ params }) => {
        approvedPath = params.id;
        decide(Number(params.id));
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorOfertaPorAprobar />);

    await user.click(await screen.findByRole('button', { name: 'Aprobar Tecnicatura en Administración' }));
    const dialog = await screen.findByRole('dialog');
    expect(within(dialog).getByText('Tecnicatura en Administración')).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Aprobar' }));

    await waitFor(() => expect(screen.queryByText('Tecnicatura en Administración')).not.toBeInTheDocument());
    expect(screen.getByText('Curso de Excel Avanzado')).toBeInTheDocument();
    expect(approvedPath).toBe('1');
  });

  it('rejects a cycle from its row with a reason of at least the minimum length', async () => {
    const decide = serveCycles(cycles);
    const bodies = [];
    server.use(
      http.post(`${API}/academic-offering-cycles/:id/reject`, async ({ params, request }) => {
        bodies.push(await request.json());
        decide(Number(params.id));
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorOfertaPorAprobar />);

    await user.click(await screen.findByRole('button', { name: 'Rechazar Curso de Excel Avanzado' }));
    const dialog = await screen.findByRole('dialog');
    await user.type(within(dialog).getByRole('textbox'), 'Faltan los horarios');
    await user.click(within(dialog).getByRole('button', { name: 'Rechazar' }));

    await waitFor(() => expect(screen.queryByText('Curso de Excel Avanzado')).not.toBeInTheDocument());
    expect(screen.getByText('Tecnicatura en Administración')).toBeInTheDocument();
    expect(bodies).toEqual([{ reason: 'Faltan los horarios' }]);
  });

  it('keeps the rejection dialog open and does not send a reason shorter than the minimum', async () => {
    const bodies = [];
    serveCycles(cycles);
    server.use(
      http.post(`${API}/academic-offering-cycles/:id/reject`, async ({ request }) => {
        bodies.push(await request.json());
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorOfertaPorAprobar />);

    await user.click(await screen.findByRole('button', { name: 'Rechazar Tecnicatura en Administración' }));
    const dialog = await screen.findByRole('dialog');
    await user.type(within(dialog).getByRole('textbox'), 'Corto');
    await user.click(within(dialog).getByRole('button', { name: 'Rechazar' }));

    expect(await within(dialog).findByText('El motivo debe tener al menos 10 caracteres.')).toBeInTheDocument();
    expect(bodies).toEqual([]);
    expect(screen.getByRole('dialog')).toBeInTheDocument();
  });
});
