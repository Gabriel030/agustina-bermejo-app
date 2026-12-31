import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { QueryClientProvider } from '@tanstack/react-query';
import { createQueryClient } from '@/api/queryClient';
import { toast } from '@/components/ui/toast-store';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { statusMatrix } from '@/test/fixtures/reports';
import { PLAN_VERSIONS } from '@/test/fixtures/curriculumPlans';
import { StatusMatrixPage } from '@/features/reports/pages/StatusMatrixPage';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const API = 'http://localhost:8080';
const ROUTE = '/administrativo/reportes/matriz-de-estados?programId=9&planId=12';
const ALL_CODES = ['reports.read_status_matrix', 'reports.export', 'reports.read', 'reports.configure_signatories', 'identity.export_personal_data'];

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
  return renderWithProviders(<StatusMatrixPage />, { route });
}

function renderWithGlobalMutationPolicy(route = ROUTE) {
  return render(
    <QueryClientProvider client={createQueryClient()}>
      <MemoryRouter initialEntries={[route]}>
        <StatusMatrixPage />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

function rowOf(name) {
  return screen.getByText(name).closest('tr');
}

describe('StatusMatrixPage', () => {
  beforeEach(() => {
    mockReferenceData();
    URL.createObjectURL = vi.fn(() => 'blob:matrix');
    URL.revokeObjectURL = vi.fn();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('asks for a plan before loading the matrix', async () => {
    renderPage('/administrativo/reportes/matriz-de-estados');

    expect(await screen.findByText('Elegí un plan para ver la matriz')).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
  });

  it('groups the filters under a Parámetros card and keeps the search outside of it', async () => {
    renderPage();
    await screen.findByText('Acosta, Lucía');

    const parameters = screen.getByRole('heading', { name: 'Parámetros' }).closest('div[class*="rounded"]');
    expect(within(parameters).getByLabelText('Carrera')).toBeInTheDocument();
    expect(within(parameters).getByLabelText('Año de ingreso')).toBeInTheDocument();
    expect(within(parameters).queryByRole('searchbox')).not.toBeInTheDocument();
    expect(screen.getByRole('searchbox', { name: 'Buscar alumno' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Firmantes del reporte|Ver firmantes del reporte/ })).toBeInTheDocument();
  });

  it('draws one column per subject and a text status pill in every cell', async () => {
    renderPage();

    expect(await screen.findByRole('columnheader', { name: 'Programación I' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Base de datos' })).toBeInTheDocument();
    const acosta = within(rowOf('Acosta, Lucía'));
    expect(acosta.getByText('Final pendiente')).toBeInTheDocument();
    expect(acosta.getByText('Aprobada')).toBeInTheDocument();
    expect(acosta.getByText('Cursando')).toBeInTheDocument();
    expect(within(rowOf('Benítez, Martín')).getByText('Recursa')).toBeInTheDocument();
    expect(within(rowOf('Cabrera, Sofía')).getByText('Sin cursar')).toBeInTheDocument();
  });

  it('sends the pending-finals filter to the server when the student checkbox is checked', async () => {
    const user = userEvent.setup();
    let requested;
    server.use(
      http.get(`${API}/reports/status-matrix`, ({ request }) => {
        requested = new URL(request.url);
        return HttpResponse.json(statusMatrix());
      }),
    );
    renderPage();
    await screen.findByText('Acosta, Lucía');

    await user.click(screen.getByRole('button', { name: 'Finales pendientes' }));

    await waitFor(() => expect(requested.searchParams.get('pendingFinals')).toBe('true'));
    expect(requested.searchParams.get('planId')).toBe('12');
  });

  it('searches students by the text typed in the search field', async () => {
    const user = userEvent.setup();
    let requested;
    server.use(
      http.get(`${API}/reports/status-matrix`, ({ request }) => {
        requested = new URL(request.url);
        return HttpResponse.json(statusMatrix());
      }),
    );
    renderPage();
    await screen.findByText('Acosta, Lucía');

    await user.type(screen.getByRole('searchbox', { name: 'Buscar alumno' }), 'Benítez');

    await waitFor(() => expect(requested.searchParams.get('q')).toBe('Benítez'));
  });

  it('offers to clear the filters when they match no student', async () => {
    const user = userEvent.setup();
    let requested;
    server.use(
      http.get(`${API}/reports/status-matrix`, ({ request }) => {
        requested = new URL(request.url);
        const filtered = requested.searchParams.get('pendingFinals') === 'true';
        return HttpResponse.json(filtered ? statusMatrix({ items: [], totalElements: 0 }) : statusMatrix());
      }),
    );
    renderPage();
    await screen.findByText('Acosta, Lucía');

    await user.click(screen.getByRole('button', { name: 'Finales pendientes' }));
    await user.click(await screen.findByRole('button', { name: 'Limpiar filtros' }));

    expect(await screen.findByText('Acosta, Lucía')).toBeInTheDocument();
    expect(requested.searchParams.get('pendingFinals')).toBeNull();
  });

  it('explains the missing permission when the matrix is forbidden', async () => {
    server.use(http.get(`${API}/reports/status-matrix`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('No tenés permiso para ver esta matriz');
  });

  it('reports a failed export only inline, without a duplicate global toast', async () => {
    const user = userEvent.setup();
    const errorToast = vi.spyOn(toast, 'error');
    server.use(http.get(`${API}/reports/status-matrix/export`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderWithGlobalMutationPolicy();
    await screen.findByText('Acosta, Lucía');

    await user.click(screen.getByRole('button', { name: 'Exportar' }));
    await user.click(await screen.findByRole('menuitem', { name: /PDF con membrete/ }));

    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos generar el PDF.');
    expect(errorToast).not.toHaveBeenCalled();
  });

  it('retries the matrix after a server failure', async () => {
    const user = userEvent.setup();
    server.use(http.get(`${API}/reports/status-matrix`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 }), { once: true }));
    renderPage();

    expect(await screen.findByText('No pudimos cargar la matriz.')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));
    expect(await screen.findByText('Acosta, Lucía')).toBeInTheDocument();
  });

  it('downloads the PDF with the file name the server returns', async () => {
    const user = userEvent.setup();
    let requested;
    server.use(
      http.get(`${API}/reports/status-matrix/export`, ({ request }) => {
        requested = new URL(request.url);
        return new HttpResponse(new Uint8Array([37, 80, 68, 70]), {
          headers: { 'Content-Type': 'application/pdf', 'Content-Disposition': 'attachment; filename="matriz-de-estados-2026-12-14.pdf"' },
        });
      }),
    );
    renderPage();
    await screen.findByText('Acosta, Lucía');

    await user.click(screen.getByRole('button', { name: 'Exportar' }));
    await user.click(await screen.findByRole('menuitem', { name: /PDF con membrete/ }));

    expect(await screen.findByText('Listo: matriz-de-estados-2026-12-14.pdf se descargó.')).toBeInTheDocument();
    expect(requested.searchParams.get('format')).toBe('PDF');
    expect(requested.searchParams.get('planId')).toBe('12');
    expect(URL.createObjectURL).toHaveBeenCalled();
  });

  it('offers a retry with the same options when the export fails', async () => {
    const user = userEvent.setup();
    const formats = [];
    server.use(
      http.get(`${API}/reports/status-matrix/export`, ({ request }) => {
        const format = new URL(request.url).searchParams.get('format');
        formats.push(format);
        if (formats.length === 1) return HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 });
        return new HttpResponse(new Uint8Array([80, 75]), {
          headers: { 'Content-Type': 'application/vnd.openxmlformats', 'Content-Disposition': 'attachment; filename="matriz.xlsx"' },
        });
      }),
    );
    renderPage();
    await screen.findByText('Acosta, Lucía');

    await user.click(screen.getByRole('button', { name: 'Exportar' }));
    await user.click(await screen.findByRole('menuitem', { name: /Planilla/ }));
    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos generar la planilla.');

    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Listo: matriz.xlsx se descargó.')).toBeInTheDocument();
    expect(formats).toEqual(['XLSX', 'XLSX']);
  });

  it('disables the export and explains why when the role cannot export', async () => {
    server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['reports.read_status_matrix'] })));
    renderPage();
    await screen.findByText('Acosta, Lucía');

    expect(screen.getByRole('button', { name: 'Exportar' })).toBeDisabled();
    expect(screen.getByText('Tu rol puede ver este reporte pero no exportarlo. Pedile acceso a Dirección.')).toBeInTheDocument();
  });

  it('mentions the DNI in the export menu only for roles that see personal data', async () => {
    const user = userEvent.setup();
    server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['reports.read_status_matrix', 'reports.export'] })));
    renderPage();
    await screen.findByText('Acosta, Lucía');

    await user.click(screen.getByRole('button', { name: 'Exportar' }));
    await screen.findByRole('menuitem', { name: /PDF con membrete/ });

    expect(screen.queryByText(/Incluye el DNI de los alumnos/)).not.toBeInTheDocument();
  });

  it('shows the DNI note in the export menu for roles with personal data permission', async () => {
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Acosta, Lucía');

    await user.click(screen.getByRole('button', { name: 'Exportar' }));

    expect(await screen.findByText(/Incluye el DNI de los alumnos/)).toBeInTheDocument();
  });
});
