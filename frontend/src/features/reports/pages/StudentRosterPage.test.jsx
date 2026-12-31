import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { studentRoster } from '@/test/fixtures/reports';
import { PLAN_VERSIONS } from '@/test/fixtures/curriculumPlans';
import { StudentRosterPage } from '@/features/reports/pages/StudentRosterPage';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const API = 'http://localhost:8080';
const ROUTE = '/administrativo/reportes/nomina-de-alumnos?programId=9&planId=12';
const ALL_CODES = ['reports.read_student_roster', 'reports.export', 'identity.export_personal_data'];

function mockReferenceData() {
  server.use(
    http.get(`${API}/programs`, () => HttpResponse.json([{ id: 9, name: 'Tecnicatura en Programación', status: 'ACTIVE' }])),
    http.get(`${API}/programs/9/curriculum-plans`, () => HttpResponse.json(PLAN_VERSIONS)),
    http.get(`${API}/programs/9/cohorts`, () =>
      HttpResponse.json([
        { id: 5, code: '2024-A', planId: 12 },
        { id: 6, code: '2025-B', planId: 13 },
      ]),
    ),
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ALL_CODES })),
  );
}

function renderPage(route = ROUTE) {
  return renderWithProviders(<StudentRosterPage />, { route });
}

function rowOf(name) {
  return screen.getByText(name).closest('tr');
}

function listenToRosterRequests() {
  const requests = [];
  server.use(
    http.get(`${API}/reports/student-roster`, ({ request }) => {
      requests.push(new URL(request.url));
      return HttpResponse.json(studentRoster());
    }),
  );
  return requests;
}

describe('StudentRosterPage', () => {
  beforeEach(() => {
    mockReferenceData();
    URL.createObjectURL = vi.fn(() => 'blob:roster');
    URL.revokeObjectURL = vi.fn();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('asks for a plan before loading the roster', async () => {
    renderPage('/administrativo/reportes/nomina-de-alumnos');

    expect(await screen.findByText('Elegí un plan para ver la nómina')).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
  });

  it('draws the student, DNI, cohort, entry year, condition and active subjects columns', async () => {
    renderPage();

    expect(await screen.findByText('Acosta, Lucía')).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'DNI' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Año de ingreso' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Condición' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Materias en curso' })).toBeInTheDocument();
    const acosta = within(rowOf('Acosta, Lucía'));
    expect(acosta.getByText('27456121')).toBeInTheDocument();
    expect(acosta.getByText('Alumno regular')).toBeInTheDocument();
    expect(within(rowOf('Benítez, Martín')).getByText('Alumno no regular')).toBeInTheDocument();
  });

  it('asks the server for regular students by default', async () => {
    const requests = listenToRosterRequests();
    renderPage();
    await screen.findByText('Acosta, Lucía');

    expect(requests.at(-1).searchParams.get('condition')).toBe('REGULAR');
    expect(screen.getByLabelText('Condición')).toHaveValue('REGULAR');
  });

  it('sends the condition the user picks to the server', async () => {
    const user = userEvent.setup();
    const requests = listenToRosterRequests();
    renderPage();
    await screen.findByText('Acosta, Lucía');

    await user.selectOptions(screen.getByLabelText('Condición'), 'ALL');

    await waitFor(() => expect(requests.at(-1).searchParams.get('condition')).toBe('ALL'));
  });

  it('offers to clear the filters when they match no student', async () => {
    const user = userEvent.setup();
    server.use(
      http.get(`${API}/reports/student-roster`, ({ request }) => {
        const condition = new URL(request.url).searchParams.get('condition');
        return HttpResponse.json(condition === 'NOT_REGULAR' ? studentRoster({ items: [], totalElements: 0 }) : studentRoster());
      }),
    );
    renderPage();
    await screen.findByText('Acosta, Lucía');

    await user.selectOptions(screen.getByLabelText('Condición'), 'NOT_REGULAR');
    await user.click(await screen.findByRole('button', { name: 'Limpiar filtros' }));

    expect(await screen.findByText('Acosta, Lucía')).toBeInTheDocument();
    expect(screen.getByLabelText('Condición')).toHaveValue('REGULAR');
  });

  it('shows the plan empty state when the plan has no students', async () => {
    server.use(http.get(`${API}/reports/student-roster`, () => HttpResponse.json(studentRoster({ items: [], totalElements: 0 }))));
    renderPage();

    expect(await screen.findByText('Este plan todavía no tiene alumnos')).toBeInTheDocument();
  });

  it('explains the missing permission when the roster is forbidden', async () => {
    server.use(http.get(`${API}/reports/student-roster`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('No tenés permiso para ver esta nómina');
  });

  it('downloads the PDF with the file name the server returns', async () => {
    const user = userEvent.setup();
    let requested;
    server.use(
      http.get(`${API}/reports/student-roster/export`, ({ request }) => {
        requested = new URL(request.url);
        return new HttpResponse(new Uint8Array([37, 80, 68, 70]), {
          headers: { 'Content-Type': 'application/pdf', 'Content-Disposition': 'attachment; filename="nomina-de-alumnos-2026-12-25.pdf"' },
        });
      }),
    );
    renderPage();
    await screen.findByText('Acosta, Lucía');

    await user.click(screen.getByRole('button', { name: 'Exportar' }));
    await user.click(await screen.findByRole('menuitem', { name: /PDF con membrete/ }));

    expect(await screen.findByText('Listo: nomina-de-alumnos-2026-12-25.pdf se descargó.')).toBeInTheDocument();
    expect(requested.searchParams.get('format')).toBe('PDF');
    expect(requested.searchParams.get('planId')).toBe('12');
    expect(requested.searchParams.get('condition')).toBe('REGULAR');
    expect(URL.createObjectURL).toHaveBeenCalled();
  });

  it('disables the export and explains why when the role cannot export', async () => {
    server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['reports.read_student_roster'] })));
    renderPage();
    await screen.findByText('Acosta, Lucía');

    expect(screen.getByRole('button', { name: 'Exportar' })).toBeDisabled();
    expect(screen.getByText('Tu rol puede ver este reporte pero no exportarlo. Pedile acceso a Dirección.')).toBeInTheDocument();
  });
});
