import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { regularNotAttending } from '@/test/fixtures/reports';
import { PLAN_VERSIONS } from '@/test/fixtures/curriculumPlans';
import { RegularNotAttendingPage } from '@/features/reports/pages/RegularNotAttendingPage';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const API = 'http://localhost:8080';
const ROUTE = '/administrativo/reportes/regulares-sin-cursar?programId=9&planId=12';
const ALL_CODES = ['reports.read_regular_not_attending', 'reports.export', 'identity.export_personal_data'];

function mockReferenceData() {
  server.use(
    http.get(`${API}/programs`, () => HttpResponse.json([{ id: 9, name: 'Tecnicatura en Programación', status: 'ACTIVE' }])),
    http.get(`${API}/programs/9/curriculum-plans`, () => HttpResponse.json(PLAN_VERSIONS)),
    http.get(`${API}/programs/9/cohorts`, () =>
      HttpResponse.json([
        { id: 5, code: '2023-A', planId: 12 },
        { id: 6, code: '2024-B', planId: 13 },
      ]),
    ),
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ALL_CODES })),
  );
}

function renderPage(route = ROUTE) {
  return renderWithProviders(<RegularNotAttendingPage />, { route });
}

function rowOf(name) {
  return screen.getByText(name).closest('tr');
}

describe('RegularNotAttendingPage', () => {
  beforeEach(() => {
    mockReferenceData();
    URL.createObjectURL = vi.fn(() => 'blob:not-attending');
    URL.revokeObjectURL = vi.fn();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('asks for a plan before loading the report', async () => {
    renderPage('/administrativo/reportes/regulares-sin-cursar');

    expect(await screen.findByText('Elegí un plan para ver el reporte')).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
  });

  it('draws only the student, DNI, cohort and entry year columns', async () => {
    renderPage();
    await screen.findByText('Figueroa, Ana');

    expect(screen.getByRole('columnheader', { name: 'Alumno' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'DNI' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Cohorte' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Año de ingreso' })).toBeInTheDocument();
    expect(screen.queryByRole('columnheader', { name: 'Condición' })).not.toBeInTheDocument();
    expect(within(rowOf('Figueroa, Ana')).getByText('29110452')).toBeInTheDocument();
  });

  it('does not offer a condition filter because the report is fixed to regular students', async () => {
    renderPage();
    await screen.findByText('Figueroa, Ana');

    expect(screen.queryByLabelText('Condición')).not.toBeInTheDocument();
  });

  it('searches students by the text typed in the search field', async () => {
    const user = userEvent.setup();
    let requested;
    server.use(
      http.get(`${API}/reports/regular-not-attending`, ({ request }) => {
        requested = new URL(request.url);
        return HttpResponse.json(regularNotAttending());
      }),
    );
    renderPage();
    await screen.findByText('Figueroa, Ana');

    await user.type(screen.getByRole('searchbox', { name: 'Buscar alumno' }), 'Giménez');

    await waitFor(() => expect(requested.searchParams.get('q')).toBe('Giménez'));
  });

  it('shows the report empty state when no regular student is out of subjects', async () => {
    server.use(http.get(`${API}/reports/regular-not-attending`, () => HttpResponse.json(regularNotAttending({ items: [], totalElements: 0 }))));
    renderPage();

    expect(await screen.findByText('No hay alumnos regulares sin materias en curso')).toBeInTheDocument();
  });

  it('explains the missing permission when the report is forbidden', async () => {
    server.use(http.get(`${API}/reports/regular-not-attending`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('No tenés permiso para ver este reporte');
  });

  it('retries the report after a server failure', async () => {
    const user = userEvent.setup();
    server.use(http.get(`${API}/reports/regular-not-attending`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 }), { once: true }));
    renderPage();

    expect(await screen.findByText('No pudimos cargar el reporte.')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));
    expect(await screen.findByText('Figueroa, Ana')).toBeInTheDocument();
  });

  it('downloads the planilla with the requested format and the file name the server returns', async () => {
    const user = userEvent.setup();
    let requested;
    server.use(
      http.get(`${API}/reports/regular-not-attending/export`, ({ request }) => {
        requested = new URL(request.url);
        return new HttpResponse(new Uint8Array([80, 75]), {
          headers: { 'Content-Type': 'application/vnd.openxmlformats', 'Content-Disposition': 'attachment; filename="regulares-sin-cursar.xlsx"' },
        });
      }),
    );
    renderPage();
    await screen.findByText('Figueroa, Ana');

    await user.click(screen.getByRole('button', { name: 'Exportar' }));
    await user.click(await screen.findByRole('menuitem', { name: /Planilla/ }));

    expect(await screen.findByText('Listo: regulares-sin-cursar.xlsx se descargó.')).toBeInTheDocument();
    expect(requested.searchParams.get('format')).toBe('XLSX');
    expect(requested.searchParams.get('planId')).toBe('12');
  });

  it('disables the export and explains why when the role cannot export', async () => {
    server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['reports.read_regular_not_attending'] })));
    renderPage();
    await screen.findByText('Figueroa, Ana');

    expect(screen.getByRole('button', { name: 'Exportar' })).toBeDisabled();
    expect(screen.getByText('Tu rol puede ver este reporte pero no exportarlo. Pedile acceso a Dirección.')).toBeInTheDocument();
  });
});
