import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithAppCache } from '@/test/renderWithAppCache';
import { contractList, contractObject } from '@/test/fixtures/fromContract';
import { PreceptorInicio } from '@/features/workspace/pages/StaffHome';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: ['PRECEPTOR'] } }),
}));

const API = 'http://localhost:8080';
const daysAgo = (days) => new Date(Date.now() - days * 86400000).toISOString();
const queue = (id, overrides = {}) => ({ id, kind: 'PROGRAM_SECTION', name: `Comisión ${id}`, termName: '2026', capacity: 10, occupied: 8, free: 2, waiting: 3, nextExpiry: null, ...overrides });

function serve({ justifications = [{ classDate: daysAgo(6).slice(0, 10) }], applications = [{ requestedAt: daysAgo(2), admissionInvoice: null }], queues = [queue(1)] } = {}) {
  server.use(
    http.get(`${API}/me/modules`, () => HttpResponse.json(contractObject('/me/modules', { billing: { mode: 'FULL' } }))),
    http.get(`${API}/attendance/justifications`, () => HttpResponse.json(contractList('/attendance/justifications', justifications))),
    http.get(`${API}/program-enrollment-applications/pending`, () => HttpResponse.json(contractList('/program-enrollment-applications/pending', applications))),
    http.get(`${API}/waitlists`, ({ request }) => {
      const page = Number(new URL(request.url).searchParams.get('page'));
      return HttpResponse.json({ ...contractList('/waitlists', queues.slice(page, page + 1)), page, totalElements: queues.length });
    }),
    http.get(`${API}/exam-boards`, () => HttpResponse.json(contractList('/exam-boards', []))),
    http.get(`${API}/holidays`, () => HttpResponse.json(contractList('/holidays', []))),
    http.get(`${API}/terms`, () => HttpResponse.json(contractList('/terms', []))),
    http.get(`${API}/analytics/attendance-risk/count`, () => HttpResponse.json({ total: 0, free: 0, nearLimit: 0 })),
  );
}

async function readyCard(title) {
  return waitFor(() => {
    const element = screen.getByRole('article', { name: title });
    if (element.querySelector('[aria-busy]')) throw new Error('card still loading');
    return element;
  });
}

const render = () => renderWithAppCache(<PreceptorInicio />, { route: '/preceptor/inicio' });

describe('PreceptorInicio', () => {
  it('shows each pending type with its count, oldest age and listing link', async () => {
    serve();
    render();
    const justifications = await readyCard('Justificaciones');
    expect(within(justifications).getByText('1')).toBeInTheDocument();
    expect(within(justifications).getByRole('link', { name: 'Justificaciones' })).toHaveAttribute('href', '/preceptor/solicitudes-de-asistencia?tab=justificaciones');
    const applications = await readyCard('Solicitudes de ingreso');
    expect(within(applications).getByRole('link', { name: 'Solicitudes de ingreso' })).toHaveAttribute('href', '/preceptor/solicitudes-de-ingreso');
    expect(within(applications).getByText('Más antiguo: hace 2 días')).toBeInTheDocument();
    const waitlists = await readyCard('Listas de espera con cupo libre');
    expect(within(waitlists).getByRole('link', { name: 'Listas de espera con cupo libre' })).toHaveAttribute('href', '/preceptor/inscripciones/listas-de-espera');
    expect(screen.getByRole('region', { name: 'Alumnos en riesgo' })).toBeInTheDocument();
  });

  it('counts only queues with waiting students and free seats across every page', async () => {
    serve({ queues: [queue(1), queue(2, { free: 0 }), queue(3, { waiting: 0 }), queue(4), queue(5, { free: null }), queue(6)] });
    render();
    const waitlists = await readyCard('Listas de espera con cupo libre');
    expect(await within(waitlists).findByText('3')).toBeInTheDocument();
  });

  it('shows all clear with upcoming events when there is nothing pending', async () => {
    serve({ justifications: [], applications: [], queues: [] });
    render();
    expect(await screen.findByRole('heading', { name: 'Todo al día' })).toBeInTheDocument();
    expect(screen.getByRole('article', { name: 'Próximos eventos' })).toBeInTheDocument();
  });
});
