import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithAppCache } from '@/test/renderWithAppCache';
import { recordApiRequests } from '@/test/recordApiRequests';
import { settledRequests } from '@/test/apiRequestCount';
import { errorBody } from '@/test/fixtures/errors';
import { contractList, contractObject } from '@/test/fixtures/fromContract';
import { currentMonth } from '@/features/billing';
import { DirectorInicio } from '@/features/workspace/pages/StaffHome';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Diana', apellido: 'Directora', roles: ['DIRECTOR'] } }),
}));

const API = 'http://localhost:8080';

const BACKUP_SUMMARY = { consecutiveFailures: 0, hoursSinceLastCompleteBackup: 3, lastCompleteBackupAt: '2026-12-16T05:00:00Z', potentialLossHours: 3, targetRpoHours: 24 };
const BACKUP_OK = { state: 'OK', summary: BACKUP_SUMMARY };

function serve({ billing = 'FULL', approvals = 3, free = 2, debtors = 5, onTime = 87, backup = BACKUP_OK, whatsApp, rules, runs = [], failing = [] } = {}) {
  const json = (path, body) =>
    http.get(`${API}${path}`, () => (failing.includes(path) ? HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 }) : HttpResponse.json(body)));
  server.use(
    json('/me/modules', contractObject('/me/modules', { billing: { mode: billing } })),
    json('/approvals/pending-count', contractObject('/approvals/pending-count', { total: approvals })),
    json('/analytics/attendance-risk/count', { total: free + 1, free, nearLimit: 1 }),
    json('/financial-dashboard', contractObject('/financial-dashboard', { studentsInDebt: debtors, totalsByCurrency: [{ totalDebt: { currency: 'ARS', amount: '1.00' }, monthlyCollected: { currency: 'ARS', amount: '1.00' }, monthlyDebt: { currency: 'ARS', amount: '1.00' }, monthlyProjected: { currency: 'ARS', amount: '1.00' } }] })),
    json('/billing/metrics/on-time-payment', { currency: 'ARS', months: [currentMonth()], series: [{ key: 'onTimePercent', values: [onTime] }] }),
    json('/backups/status', contractObject('/backups/status', { tiers: [], alerts: [], disk: null, lastRestoreTest: null, ...backup })),
    json('/institute-settings/notifications/whatsapp', contractObject('/institute-settings/notifications/whatsapp', whatsApp ?? { enabled: true, providerConfigured: true, pendingRequirements: [] })),
    json('/debt-block-rules', contractList('/debt-block-rules', rules ?? [{ context: 'SUBJECT_ENROLLMENT', blocks: true, effective: true }, { context: 'FINAL_EXAM', blocks: false, effective: false }])),
    json('/monthly-invoice-runs', contractList('/monthly-invoice-runs', runs)),
    json('/holidays', contractList('/holidays', [])),
    json('/terms', contractList('/terms', [])),
    json('/exam-boards', contractList('/exam-boards', [])),
  );
}

async function readyCard(title) {
  return waitFor(() => {
    return screen.getByRole('link', { name: new RegExp(title, 'i') });
  });
}

async function readyRow(label) {
  return waitFor(() => {
    const row = screen.getByText(label, { selector: 'span' }).closest('a');
    if (!row) throw new Error('row still loading');
    return row;
  });
}

describe('DirectorHome', () => {
  it('shows the role label and greeting', async () => {
    serve();
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    expect(screen.getByText('ADMIN')).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Hola, Diana');
    await readyCard('Aprobaciones');
  });

  it('shows the four summary cards with their numbers and destinations', async () => {
    serve();
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    const approvals = await readyCard('Aprobaciones');
    expect(within(approvals).getByText('3')).toBeInTheDocument();
    expect(approvals).toHaveAttribute('href', '/director/aprobaciones');
    const debt = await readyCard('Alumnos con deuda vencida');
    expect(within(debt).getByText('5')).toBeInTheDocument();
    expect(debt).toHaveAttribute('href', '/director/financiero');
    const free = await readyCard('Libres por inasistencias');
    expect(within(free).getByText('2')).toBeInTheDocument();
    expect(free).toHaveAttribute('href', '/director/asistencia/en-riesgo?status=FREE');
    const onTime = await readyCard('Pago a término');
    expect(within(onTime).getByText(/87/)).toBeInTheDocument();
    expect(onTime).toHaveAttribute('href', '/director/financiero');
  });

  it('says how many procedures wait for a decision under the greeting', async () => {
    serve({ approvals: 3 });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    expect(await screen.findByText('Tenés 3 trámites esperando tu decisión.')).toBeInTheDocument();
  });

  it('uses the singular in the sentence when one procedure waits', async () => {
    serve({ approvals: 1 });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    expect(await screen.findByText('Tenés 1 trámite esperando tu decisión.')).toBeInTheDocument();
  });

  it('says nothing waits when the approvals count is zero', async () => {
    serve({ approvals: 0 });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    expect(await screen.findByText('No tenés trámites esperando tu decisión.')).toBeInTheDocument();
  });

  it('leaves the pending decisions to the approvals card without a separate block', async () => {
    serve({ approvals: 3 });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    expect(within(await readyCard('Aprobaciones')).getByText('3')).toBeInTheDocument();
    expect(screen.queryByText('Para decidir')).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Ver todas' })).not.toBeInTheDocument();
  });

  it('shows a dash when the on time payment has no data', async () => {
    serve({ onTime: null });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    expect(within(await readyCard('Pago a término')).getByText('—')).toBeInTheDocument();
  });

  it('hides billing cards and rows when billing is off', async () => {
    serve({ billing: 'OFF' });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    await readyCard('Aprobaciones');
    await readyRow('Último backup');
    expect(screen.queryByRole('link', { name: /Alumnos con deuda vencida/i })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /Pago a término/i })).not.toBeInTheDocument();
    expect(screen.queryByText('Bloqueo por deuda')).not.toBeInTheDocument();
    expect(screen.queryByText('Emisión mensual')).not.toBeInTheDocument();
  });

  it('keeps the other cards when one fails and lets retry', async () => {
    serve({ failing: ['/approvals/pending-count'] });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    const failed = (await screen.findAllByRole('alert'))[0].closest('article');
    expect(failed).toHaveAccessibleName('Aprobaciones');
    expect(within(await readyCard('Libres por inasistencias')).getByText('2')).toBeInTheDocument();
  });

  it('shows the institute status rows with a pill and a link each', async () => {
    serve({ runs: [{ period: '2026-11-01', status: 'COMPLETED', mode: 'REAL', startedAt: '2026-11-01T03:00:00Z' }] });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    const backup = await readyRow('Último backup');
    expect(backup).toHaveAttribute('href', '/director/backups');
    expect(within(backup).getByText('Al día')).toBeInTheDocument();
    const whatsApp = await readyRow('WhatsApp por API');
    expect(whatsApp).toHaveAttribute('href', '/director/whatsapp');
    expect(within(whatsApp).getByText('Activo')).toBeInTheDocument();
    const debtBlock = await readyRow('Bloqueo por deuda');
    expect(debtBlock).toHaveAttribute('href', '/director/bloqueo-por-deuda');
    expect(within(debtBlock).getByText('Activo')).toBeInTheDocument();
    expect(within(debtBlock).getByText('Bloquea: Anotarse a materias')).toBeInTheDocument();
    const monthlyRun = await readyRow('Emisión mensual');
    expect(monthlyRun).toHaveAttribute('href', '/director/emision-mensual');
    expect(within(monthlyRun).getByText('Completada')).toBeInTheDocument();
    expect(within(monthlyRun).getByText('Período Noviembre 2026')).toBeInTheDocument();
  });

  it('shows not configured states in neutral pills', async () => {
    serve({
      backup: { state: 'NOT_CONFIGURED', summary: { ...BACKUP_SUMMARY, lastCompleteBackupAt: null, hoursSinceLastCompleteBackup: null, potentialLossHours: null } },
      whatsApp: { enabled: false, providerConfigured: false, pendingRequirements: ['PROVIDER'] },
      rules: [{ context: 'SUBJECT_ENROLLMENT', blocks: false, effective: false }],
    });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    expect(within(await readyRow('Último backup')).getByText('Sin configurar')).toBeInTheDocument();
    expect(within(await readyRow('WhatsApp por API')).getByText('Sin configurar')).toBeInTheDocument();
    expect(within(await readyRow('Bloqueo por deuda')).getByText('Desactivado')).toBeInTheDocument();
    expect(within(await readyRow('Emisión mensual')).getByText('Sin corridas')).toBeInTheDocument();
  });

  it('reports a failed status row without breaking the page', async () => {
    serve({ failing: ['/backups/status'] });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    await readyCard('Aprobaciones');
    await waitFor(() => expect(screen.getAllByRole('alert').some((alert) => alert.textContent.includes('No pudimos cargarlo'))).toBe(true));
    expect(await readyRow('WhatsApp por API')).toBeInTheDocument();
  });

  it('requests each source once', async () => {
    serve();
    const recorder = recordApiRequests();
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    await readyCard('Pago a término');
    await readyRow('Emisión mensual');
    const requests = await settledRequests(recorder);
    recorder.stop();
    expect(recorder.duplicates()).toEqual([]);
    expect(requests.filter((request) => request.startsWith('GET /me/modules'))).toHaveLength(1);
    expect(requests.filter((request) => request.startsWith('GET /financial-dashboard'))).toHaveLength(1);
  });

  it('does not request billing sources when billing is off', async () => {
    serve({ billing: 'OFF' });
    const recorder = recordApiRequests();
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    await readyCard('Aprobaciones');
    const requests = await settledRequests(recorder);
    recorder.stop();
    expect(requests.filter((request) => /financial-dashboard|billing\/metrics|debt-block-rules|monthly-invoice-runs/.test(request))).toEqual([]);
  });

  it('replaces the page with an access message when every card is forbidden', async () => {
    serve({ billing: 'OFF' });
    server.use(
      http.get(`${API}/approvals/pending-count`, () => HttpResponse.json(errorBody('ACCESS_DENIED'), { status: 403 })),
      http.get(`${API}/analytics/attendance-risk/count`, () => HttpResponse.json(errorBody('ACCESS_DENIED'), { status: 403 })),
    );
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
  });
});
