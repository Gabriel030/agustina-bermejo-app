import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { contractList } from '@/test/fixtures/fromContract';
import { DirectorMateriasPorAprobar } from '@/features/academic-structure/pages/DirectorMateriasPorAprobar';

const API = 'http://localhost:8080';

const subjects = contractList('/subjects', [
  { id: 1, code: 'MAT-101', name: 'Análisis Matemático', status: 'PENDING_APPROVAL', programNames: ['Tecnicatura en Administración'], weeklyHours: 4, weeklyHoursLab: 2, evaluationSchemeId: null, rejectionReason: null },
  { id: 2, code: 'EXL-201', name: 'Excel Avanzado', status: 'PENDING_APPROVAL', programNames: [], weeklyHours: 3, weeklyHoursLab: 0, evaluationSchemeId: null, rejectionReason: null },
]);

function serveSubjects(initial) {
  let pending = initial;
  server.use(http.get(`${API}/subjects`, () => HttpResponse.json(pending)));
  return (decidedId) => {
    pending = pending.filter((subject) => subject.id !== decidedId);
  };
}

describe('DirectorMateriasPorAprobar', () => {
  it('lists the pending subjects asking only for PENDING_APPROVAL', async () => {
    let requestedStatus = null;
    server.use(
      http.get(`${API}/subjects`, ({ request }) => {
        requestedStatus = new URL(request.url).searchParams.get('status');
        return HttpResponse.json(subjects);
      }),
    );
    renderWithProviders(<DirectorMateriasPorAprobar />);

    expect(await screen.findByText('Análisis Matemático')).toBeInTheDocument();
    expect(screen.getByText('Excel Avanzado')).toBeInTheDocument();
    expect(screen.getByText('Tecnicatura en Administración')).toBeInTheDocument();
    expect(screen.getByText('Sin carrera')).toBeInTheDocument();
    expect(screen.getByText('6 h')).toBeInTheDocument();
    expect(requestedStatus).toBe('PENDING_APPROVAL');
  });

  it('shows an empty state when nothing is pending', async () => {
    serveSubjects([]);
    renderWithProviders(<DirectorMateriasPorAprobar />);

    expect(await screen.findByText('No hay materias esperando tu decisión')).toBeInTheDocument();
  });

  it('shows a retryable error when the list fails', async () => {
    server.use(http.get(`${API}/subjects`, () => new HttpResponse(null, { status: 500 })));
    renderWithProviders(<DirectorMateriasPorAprobar />);

    expect(await screen.findByText('No pudimos cargar las materias por aprobar.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('approves a subject from its row after confirming, and the row leaves the list', async () => {
    const decide = serveSubjects(subjects);
    let approvedId = null;
    server.use(
      http.post(`${API}/subjects/:id/approve`, ({ params }) => {
        approvedId = params.id;
        decide(Number(params.id));
        return HttpResponse.json({ ...subjects[0], status: 'ACTIVE' });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorMateriasPorAprobar />);

    await user.click(await screen.findByRole('button', { name: 'Aprobar Análisis Matemático' }));
    const dialog = await screen.findByRole('dialog');
    expect(within(dialog).getByText('Análisis Matemático')).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Aprobar' }));

    await waitFor(() => expect(screen.queryByText('Análisis Matemático')).not.toBeInTheDocument());
    expect(screen.getByText('Excel Avanzado')).toBeInTheDocument();
    expect(approvedId).toBe('1');
  });

  it('rejects a subject from its row with a reason of at least the minimum length', async () => {
    const decide = serveSubjects(subjects);
    const bodies = [];
    server.use(
      http.post(`${API}/subjects/:id/reject`, async ({ params, request }) => {
        bodies.push(await request.json());
        decide(Number(params.id));
        return HttpResponse.json({ ...subjects[1], status: 'REJECTED' });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorMateriasPorAprobar />);

    await user.click(await screen.findByRole('button', { name: 'Rechazar Excel Avanzado' }));
    const dialog = await screen.findByRole('dialog');
    await user.type(within(dialog).getByRole('textbox'), 'Falta el programa');
    await user.click(within(dialog).getByRole('button', { name: 'Rechazar' }));

    await waitFor(() => expect(screen.queryByText('Excel Avanzado')).not.toBeInTheDocument());
    expect(screen.getByText('Análisis Matemático')).toBeInTheDocument();
    expect(bodies).toEqual([{ reason: 'Falta el programa' }]);
  });

  it('keeps the rejection dialog open and does not send a reason shorter than the minimum', async () => {
    const bodies = [];
    serveSubjects(subjects);
    server.use(
      http.post(`${API}/subjects/:id/reject`, async ({ request }) => {
        bodies.push(await request.json());
        return HttpResponse.json({ ...subjects[1], status: 'REJECTED' });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorMateriasPorAprobar />);

    await user.click(await screen.findByRole('button', { name: 'Rechazar Análisis Matemático' }));
    const dialog = await screen.findByRole('dialog');
    await user.type(within(dialog).getByRole('textbox'), 'Corto');
    await user.click(within(dialog).getByRole('button', { name: 'Rechazar' }));

    expect(await within(dialog).findByText('El motivo debe tener al menos 10 caracteres.')).toBeInTheDocument();
    expect(bodies).toEqual([]);
    expect(screen.getByRole('dialog')).toBeInTheDocument();
  });
});
