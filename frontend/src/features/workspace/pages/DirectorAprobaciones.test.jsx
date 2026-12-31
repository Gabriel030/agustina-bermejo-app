import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithAppCache } from '@/test/renderWithAppCache';
import { recordApiRequests } from '@/test/recordApiRequests';
import { settledRequests } from '@/test/apiRequestCount';
import { contractList, contractObject } from '@/test/fixtures/fromContract';
import { myModulesFixture } from '@/test/fixtures/myModules';
import { ApprovalsTypeRedirect } from '@/features/workspace/components/ApprovalsTypeRedirect';
import { DirectorAprobaciones } from '@/features/workspace/pages/DirectorAprobaciones';
import { writeTabRole } from '@/lib/activeRole';

beforeEach(() => writeTabRole('DIRECTOR'));

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: ['DIRECTOR'] } }),
}));

const API = 'http://localhost:8080';

const GRADUATION = { id: 5, studentName: 'Martina Acosta', programName: 'Profesorado', requestedAt: '2026-09-20T10:00:00', decidedAt: null, programEnrollmentId: 2, rejectionReason: null, status: 'ADMIN_VERIFIED', studentId: 7 };
const EXCEPTION = { id: 9, type: 'LATE_EXAM', studentName: 'Benjamín Coronel', requestedAt: '2026-09-21T10:00:00', decidedAt: null, decisionNotes: null, justification: 'x', programEnrollmentId: 3, programName: 'Profesorado', status: 'REQUESTED', subjectId: 40, subjectName: 'Práctica' };

function serve({ billing = 'FULL', counts = {}, gradesEnabled = true, graduations = [], exceptions = [] } = {}) {
  const emptyBilling = { items: [], page: 0, size: 50, totalElements: 0 };
  server.use(
    http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture(billing))),
    http.get(`${API}/approvals/pending-count`, () =>
      HttpResponse.json(contractObject('/approvals/pending-count', { billingAuthorizations: 0, evaluationConfigs: 0, exceptions: 0, gradePublications: 0, graduations: 0, offerings: 0, total: 0, ...counts })),
    ),
    http.get(`${API}/grade-publication/inbox/summary`, () => HttpResponse.json({ enabled: gradesEnabled, pendingCount: counts.gradePublications ?? 0 })),
    http.get(`${API}/graduation-requests`, ({ request }) => HttpResponse.json(new URL(request.url).searchParams.get('status') === 'ADMIN_VERIFIED' ? graduations : [])),
    http.get(`${API}/director-approval-requests`, () => HttpResponse.json(exceptions)),
    http.get(`${API}/section-evaluation-configs`, () => HttpResponse.json([])),
    http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json([])),
    http.get(`${API}/authorization-requests`, () => HttpResponse.json(emptyBilling)),
  );
}

function renderTray(route = '/aprobaciones') {
  return renderWithAppCache(
    <Routes>
      <Route path="/aprobaciones" element={<DirectorAprobaciones />} />
      <Route path="/aprobaciones/egresos" element={<ApprovalsTypeRedirect type="egresos" />} />
    </Routes>,
    { route },
  );
}

describe('DirectorAprobaciones', () => {
  it('shows one underlined strip with a tab per approval type and its pending count', async () => {
    serve({ counts: { graduations: 2, exceptions: 1, evaluationConfigs: 4, offerings: 0, gradePublications: 3, billingAuthorizations: 5 } });
    renderTray();
    const strip = await screen.findByRole('tablist', { name: 'Tipo de trámite' });
    await within(strip).findByRole('tab', { name: /^Egresos2$/ });
    const labels = within(strip).getAllByRole('tab').map((tab) => tab.textContent);
    expect(labels).toEqual(['Egresos2', 'Excepciones1', 'Excepciones por reclamo', 'Config. de evaluación4', 'Ciclos de oferta', 'Notas por publicar3', 'Facturación5', 'Materias', 'Horarios de comisión']);
  });

  it('shows the pending subjects count in the Materias tab', async () => {
    serve();
    server.use(
      http.get(`${API}/subjects`, () =>
        HttpResponse.json(contractList('/subjects', [{ id: 1, code: 'MAT-101', name: 'Análisis Matemático', status: 'PENDING_APPROVAL' }])),
      ),
    );
    renderTray();
    expect(await screen.findByRole('tab', { name: /^Materias1$/ })).toBeInTheDocument();
  });

  it('opens the first type that has pending items', async () => {
    serve({ counts: { exceptions: 1 }, exceptions: [EXCEPTION] });
    renderTray();
    expect(await screen.findByRole('tab', { name: /Excepciones1/, selected: true })).toBeInTheDocument();
    expect(await screen.findByRole('link', { name: /Benjamín Coronel/ })).toHaveAttribute('href', '/aprobaciones/excepciones/9');
  });

  it('opens the type named in the address and keeps the page heading single', async () => {
    serve({ counts: { graduations: 1 }, graduations: [GRADUATION] });
    renderTray('/aprobaciones?tipo=egresos');
    expect(await screen.findByRole('link', { name: /Martina Acosta/ })).toHaveAttribute('href', '/aprobaciones/egresos/5');
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Aprobaciones');
  });

  it('switches the tray when another tab is chosen', async () => {
    serve({ counts: { graduations: 1, exceptions: 1 }, graduations: [GRADUATION], exceptions: [EXCEPTION] });
    const user = userEvent.setup();
    renderTray();
    await screen.findByRole('link', { name: /Martina Acosta/ });
    await user.click(screen.getByRole('tab', { name: /Excepciones1/ }));
    expect(await screen.findByRole('link', { name: /Benjamín Coronel/ })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /Martina Acosta/ })).not.toBeInTheDocument();
  });

  it('shows Pendientes and Historial as a filled segmented control with counters', async () => {
    serve({ counts: { graduations: 1 }, graduations: [GRADUATION] });
    renderTray();
    const group = await screen.findByRole('group', { name: 'Filtrar por estado' });
    expect(within(group).getByRole('button', { name: /Pendientes/ })).toHaveAttribute('aria-pressed', 'true');
    expect(within(group).getByRole('button', { name: /Historial/ })).toBeInTheDocument();
  });

  it('hides billing and grade tabs when those modules are off', async () => {
    serve({ billing: 'OFF', gradesEnabled: false });
    renderTray();
    await screen.findByRole('tablist', { name: 'Tipo de trámite' });
    expect(screen.queryByRole('tab', { name: /Facturación/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('tab', { name: /Notas por publicar/ })).not.toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /Horarios de comisión/ })).toBeInTheDocument();
  });

  it('never requests billing authorizations when billing is off', async () => {
    serve({ billing: 'OFF' });
    const recorder = recordApiRequests();
    renderTray();
    await screen.findByRole('tablist', { name: 'Tipo de trámite' });
    const requests = await settledRequests(recorder);
    recorder.stop();
    expect(requests.filter((request) => request.startsWith('GET /authorization-requests'))).toEqual([]);
  });

  it('requests the pending count and the open tray once each', async () => {
    serve({ counts: { graduations: 1 }, graduations: [GRADUATION] });
    const recorder = recordApiRequests();
    renderTray();
    await screen.findByRole('link', { name: /Martina Acosta/ });
    const requests = await settledRequests(recorder);
    recorder.stop();
    expect(requests.filter((request) => request.startsWith('GET /approvals/pending-count'))).toHaveLength(1);
    expect(requests.filter((request) => request.startsWith('GET /graduation-requests?status=ADMIN_VERIFIED'))).toHaveLength(1);
  });

  it('redirects the old per type address into the tray keeping the other filters', async () => {
    serve({ counts: { graduations: 1 }, graduations: [GRADUATION] });
    renderTray('/aprobaciones/egresos?tab=historial');
    expect(await screen.findByRole('tab', { name: /Egresos1/, selected: true })).toBeInTheDocument();
    expect(await screen.findByRole('button', { name: /Historial/ })).toHaveAttribute('aria-pressed', 'true');
  });
});
