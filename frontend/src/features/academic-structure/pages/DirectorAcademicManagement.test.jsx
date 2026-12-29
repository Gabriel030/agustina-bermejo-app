import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { DirectorAcademicManagement } from '@/features/academic-structure/pages/DirectorAcademicManagement';
import { subjectFixture } from '@/test/fixtures/subjects';
import { contractList } from '@/test/fixtures/fromContract';

const API = 'http://localhost:8080';

const SUBJECTS = [
  subjectFixture({ id: 1, code: 'ENF101', name: 'Anatomía', status: 'ACTIVE', weeklyHours: 4, weeklyHoursLab: 2, evaluationSchemeId: 10, programNames: ['Enfermería'], activeSectionCount: 3 }),
  subjectFixture({ id: 2, code: 'ENF102', name: 'Farmacología', status: 'PENDING_APPROVAL', weeklyHours: 3 }),
  subjectFixture({ id: 3, code: 'ENF103', name: 'Bioética', status: 'REJECTED', rejectionReason: 'Sin bibliografía' }),
];

function mockBank(subjects = SUBJECTS) {
  server.use(
    http.get(`${API}/subjects`, () => HttpResponse.json(subjects)),
    http.get(`${API}/programs`, () => HttpResponse.json(contractList('/programs', [{ id: 5, name: 'Enfermería', status: 'ACTIVE' }]))),
    http.get(`${API}/programs/5/cohorts`, () =>
      HttpResponse.json(contractList('/programs/{id}/cohorts', [{ id: 1, admissionStart: '2024-03-01' }, { id: 2, admissionStart: '2025-03-01' }])),
    ),
    http.get(`${API}/evaluation-schemes`, () =>
      HttpResponse.json(contractList('/evaluation-schemes', [{ id: 10, name: 'Con final', hasFinal: true, promotionMinGrade: null }])),
    ),
  );
}

function rowOf(name) {
  return within(screen.getByRole('table')).getByText(name).closest('tr');
}

describe('DirectorAcademicManagement', () => {
  it('shows the title, the subtitle and the new subject action', async () => {
    mockBank();
    renderWithProviders(<DirectorAcademicManagement />);

    expect(await screen.findByRole('heading', { name: 'Gestión académica' })).toBeInTheDocument();
    expect(screen.getByText('Banco de materias de todas las carreras.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Nueva materia/ })).toBeInTheDocument();
  });

  it('shows the five summary cards with their legends', async () => {
    mockBank();
    renderWithProviders(<DirectorAcademicManagement />);

    const approvals = await screen.findByRole('link', { name: /Para aprobar/ });
    expect(approvals).toHaveAttribute('href', '/director/aprobaciones');
    expect(within(approvals).getByText('Pendientes de decisión')).toBeInTheDocument();
    expect(screen.getByText('En la oferta')).toBeInTheDocument();
    expect(screen.getByText('En el banco')).toBeInTheDocument();
    await waitFor(() => expect(screen.getByText('Desde 2024')).toBeInTheDocument());
    expect(screen.getByText(`Ciclo ${new Date().getFullYear()}`)).toBeInTheDocument();
  });

  it('links the summary cards to where each number is shown', async () => {
    mockBank();
    renderWithProviders(<DirectorAcademicManagement />);

    expect(await screen.findByRole('link', { name: /En el banco/ })).toHaveAttribute('href', '/director/gestion-academica?estado=activas');
    expect(await screen.findByRole('link', { name: /Comisiones activas/ })).toHaveAttribute('href', '/director/oferta-academica');
    expect(await screen.findByRole('link', { name: /En la oferta/ })).toHaveAttribute('href', '/director/oferta-academica?tab=carreras');
    expect(screen.queryByRole('link', { name: /Cohortes/ })).not.toBeInTheDocument();
  });

  it('does not link to the offer without its permission', async () => {
    mockBank();
    server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: [] })));
    renderWithProviders(<DirectorAcademicManagement />);

    expect(await screen.findByRole('link', { name: /En el banco/ })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /En la oferta/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /Comisiones activas/ })).not.toBeInTheDocument();
  });

  it('makes only subjects with a single program clickable', async () => {
    mockBank();
    renderWithProviders(<DirectorAcademicManagement />);

    await screen.findByRole('table');
    await waitFor(() => expect(rowOf('Anatomía')).toHaveAttribute('tabindex', '0'));
    expect(rowOf('Farmacología')).not.toHaveAttribute('tabindex');
  });

  it('lists every subject in one table with program, regime, hours and sections', async () => {
    mockBank();
    renderWithProviders(<DirectorAcademicManagement />);

    await screen.findByRole('table');
    const anatomy = rowOf('Anatomía');
    expect(within(anatomy).getByText('ENF101')).toBeInTheDocument();
    expect(within(anatomy).getByText('Activa')).toBeInTheDocument();
    expect(within(anatomy).getByText('Enfermería')).toBeInTheDocument();
    expect(within(anatomy).getByText('Final obligatorio')).toBeInTheDocument();
    expect(within(anatomy).getByText('6 h')).toBeInTheDocument();
    expect(within(anatomy).getByText('3')).toBeInTheDocument();

    const pharmacology = rowOf('Farmacología');
    expect(within(pharmacology).getByText('Pendiente de aprobación')).toBeInTheDocument();
    expect(within(pharmacology).getByText('Sin carrera')).toBeInTheDocument();
    expect(within(pharmacology).getByText('Sin definir')).toBeInTheDocument();
    expect(screen.getByText('Motivo: Sin bibliografía')).toBeInTheDocument();
  });

  it('links every subject to its program', async () => {
    mockBank();
    renderWithProviders(<DirectorAcademicManagement />);

    await screen.findByRole('table');
    expect(within(rowOf('Anatomía')).getByRole('link', { name: 'Programa' })).toHaveAttribute('href', '/director/gestion-academica/1/programa');
    expect(within(rowOf('Farmacología')).getByRole('link', { name: 'Programa' })).toHaveAttribute('href', '/director/gestion-academica/2/programa');
  });

  it('filters by name or code from the short search box', async () => {
    mockBank();
    const user = userEvent.setup();
    renderWithProviders(<DirectorAcademicManagement />);
    await screen.findByText('Anatomía');

    await user.type(screen.getByRole('searchbox', { name: 'Buscar materia' }), 'ENF102');

    await waitFor(() => expect(screen.queryByText('Anatomía')).not.toBeInTheDocument());
    expect(screen.getByText('Farmacología')).toBeInTheDocument();
  });

  it('approves a pending subject from its row', async () => {
    mockBank();
    let approved = false;
    server.use(
      http.post(`${API}/subjects/2/approve`, () => {
        approved = true;
        return HttpResponse.json({ ...SUBJECTS[1], status: 'ACTIVE' });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorAcademicManagement />);

    await user.click(await screen.findByRole('button', { name: /Aprobar/ }));

    await waitFor(() => expect(approved).toBe(true));
  });

  it('asks for a mandatory reason before rejecting and sends it to the backend', async () => {
    mockBank();
    let rejectBody = null;
    server.use(
      http.post(`${API}/subjects/2/reject`, async ({ request }) => {
        rejectBody = await request.json();
        return HttpResponse.json({ ...SUBJECTS[1], status: 'REJECTED', rejectionReason: rejectBody.reason });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorAcademicManagement />);

    await user.click(await screen.findByRole('button', { name: /Rechazar/ }));
    await screen.findByRole('dialog');
    expect(rejectBody).toBeNull();

    await user.click(screen.getByRole('button', { name: 'Rechazar' }));
    expect(await screen.findByText('El motivo del rechazo es obligatorio.')).toBeInTheDocument();
    expect(rejectBody).toBeNull();

    await user.type(screen.getByPlaceholderText('Motivo del rechazo'), 'Sin bibliografía');
    await user.click(screen.getByRole('button', { name: 'Rechazar' }));

    await waitFor(() => expect(rejectBody).toEqual({ reason: 'Sin bibliografía' }));
  });

  it('shows an empty state when the bank has no subjects', async () => {
    mockBank([]);
    renderWithProviders(<DirectorAcademicManagement />);

    expect(await screen.findByText('Todavía no hay materias')).toBeInTheDocument();
  });
});
