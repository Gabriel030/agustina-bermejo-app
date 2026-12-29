import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { DataImportDetailPage } from './pages/DataImportDetailPage';
import { DataImportListPage } from './pages/DataImportListPage';
import { batchErrorCount, batchFileNames, batchRowCount, blockProgress, phaseOf } from './importLabels';

const API = 'http://localhost:8080';
const STAMP = '2026-11-12T10:00:00';

function batch(overrides = {}) {
  return {
    id: 5,
    name: 'Carga inicial 2026',
    status: 'DRAFT',
    createdAt: STAMP,
    createdByName: 'Director Demo',
    validatedAt: STAMP,
    committedAt: STAMP,
    sealedAt: STAMP,
    graduationsPendingReview: 0,
    files: [],
    counters: [],
    ...overrides,
  };
}

const PERSONS_FILE = { entityType: 'PERSONS', originalName: 'personas.csv', rowCount: 120, sizeBytes: 20480, uploadedAt: STAMP };

function renderDetail() {
  return renderWithProviders(
    <Routes>
      <Route path="/director/importacion-inicial/:id" element={<DataImportDetailPage />} />
    </Routes>,
    { route: '/director/importacion-inicial/5' },
  );
}

function serveBatch(value) {
  server.use(http.get(`${API}/data-imports/5`, () => HttpResponse.json(value)));
}

describe('DataImport helpers', () => {
  it('maps each status to the step that has to be shown', () => {
    expect(phaseOf('DRAFT')).toBe('files');
    expect(phaseOf('VALIDATION_FAILED')).toBe('review');
    expect(phaseOf('COMMITTING')).toBe('progress');
    expect(phaseOf('PARTIAL')).toBe('report');
  });

  it('computes block progress only over the rows that will be imported', () => {
    expect(blockProgress({ rowsByStatus: { COMMITTED: 50, VALID: 50, ERROR: 10, UNCHANGED: 5 } })).toBe(50);
    expect(blockProgress({ rowsByStatus: { ERROR: 3 } })).toBe(0);
  });

  it('summarizes rows, errors and file names of a batch', () => {
    const files = [PERSONS_FILE, { ...PERSONS_FILE, entityType: 'PROGRAMS', originalName: 'carreras.csv', rowCount: 8 }];
    const counters = [{ entityType: 'PERSONS', rowsByStatus: { ERROR: 2, FAILED: 1, VALID: 5 } }];

    expect(batchRowCount({ files })).toBe(128);
    expect(batchFileNames({ files })).toBe('personas.csv +1');
    expect(batchFileNames({ files: [] })).toBeNull();
    expect(batchErrorCount({ counters })).toBe(3);
    expect(batchErrorCount({ counters: [] })).toBeNull();
  });
});

function servePage(items) {
  server.use(http.get(`${API}/data-imports`, () => HttpResponse.json({ items, page: 0, size: 100, totalElements: items.length })));
}

function renderList() {
  return renderWithProviders(<DataImportListPage />, { route: '/director/importacion-inicial' });
}

describe('DataImportListPage', () => {
  it('lists imports with template, file, date with time, rows, errors and a readable status', async () => {
    servePage([
      batch({
        status: 'VALIDATION_FAILED',
        files: [PERSONS_FILE],
        counters: [{ entityType: 'PERSONS', rowsByStatus: { VALID: 110, ERROR: 10 } }],
      }),
    ]);
    renderList();

    const row = (await screen.findByText('personas.csv')).closest('tr');
    ['Plantilla', 'Fecha', 'Cargó', 'Filas', 'Errores', 'Estado'].forEach((name) => {
      expect(screen.getByRole('columnheader', { name: new RegExp(name) })).toBeInTheDocument();
    });
    expect(within(row).getByText('Personas')).toBeInTheDocument();
    expect(within(row).getByText('12/11/2026 10:00')).toBeInTheDocument();
    expect(within(row).getByText('Director Demo')).toBeInTheDocument();
    expect(within(row).getByText('120')).toBeInTheDocument();
    expect(within(row).getByText('10')).toBeInTheDocument();
    expect(within(row).getByText('Con errores')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /Nueva importación/ })).toHaveAttribute('href', '/director/importacion-inicial/nueva');
  });

  it('shows a dash in errors while the batch has not been reviewed yet', async () => {
    servePage([batch({ files: [PERSONS_FILE], counters: [] })]);
    renderList();

    const row = (await screen.findByText('personas.csv')).closest('tr');

    expect(within(row).getByText('—')).toBeInTheDocument();
    expect(within(row).getByText('Borrador')).toBeInTheDocument();
  });

  it('filters by errors leaving out batches that were not reviewed', async () => {
    servePage([
      batch({ id: 1, files: [PERSONS_FILE], counters: [{ entityType: 'PERSONS', rowsByStatus: { VALID: 5, ERROR: 3 } }] }),
      batch({ id: 2, files: [{ ...PERSONS_FILE, originalName: 'carreras.csv' }], counters: [] }),
    ]);
    renderList();
    await screen.findByText('personas.csv');

    await userEvent.click(screen.getByRole('button', { name: 'Filtrar por errores' }));
    await userEvent.type(screen.getByRole('spinbutton', { name: 'errores: desde' }), '0');

    await waitFor(() => expect(screen.queryByText('carreras.csv')).not.toBeInTheDocument());
    expect(screen.getByText('personas.csv')).toBeInTheDocument();
  });

  it('shows the batch name when it has no files yet', async () => {
    servePage([batch({ files: [] })]);
    renderList();

    expect(await screen.findByText('Carga inicial 2026')).toBeInTheDocument();
    expect(screen.getByText('Sin archivos')).toBeInTheDocument();
  });

  it('pages locally ten at a time with the range footer', async () => {
    servePage(Array.from({ length: 12 }, (_, index) => batch({ id: index + 1, name: `Lote ${index + 1}`, createdAt: `2026-11-${String(index + 1).padStart(2, '0')}T10:00:00` })));
    renderList();

    expect(await screen.findByText('Mostrando 1–10 de 12')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: /Siguiente/ }));
    expect(await screen.findByText('Mostrando 11–12 de 12')).toBeInTheDocument();
  });

  it('requests every backend page so the table can sort and filter the whole list', async () => {
    const requestedPages = [];
    server.use(
      http.get(`${API}/data-imports`, ({ request }) => {
        const page = Number(new URL(request.url).searchParams.get('page'));
        requestedPages.push(page);
        const items = page === 0 ? Array.from({ length: 100 }, (_, index) => batch({ id: index + 1 })) : [batch({ id: 101 })];
        return HttpResponse.json({ items, page, size: 100, totalElements: 101 });
      }),
    );
    renderList();

    expect(await screen.findByText('Mostrando 1–10 de 101')).toBeInTheDocument();
    expect(requestedPages).toEqual([0, 1]);
  });

  it('searches by template or file name', async () => {
    servePage([
      batch({ id: 1, files: [PERSONS_FILE] }),
      batch({ id: 2, files: [{ ...PERSONS_FILE, entityType: 'PROGRAMS', originalName: 'carreras.csv' }] }),
    ]);
    renderList();
    await screen.findByText('personas.csv');
    expect(screen.getByPlaceholderText('Buscar por plantilla o archivo')).toBeInTheDocument();

    await userEvent.type(screen.getByRole('searchbox'), 'carreras');

    await waitFor(() => expect(screen.queryByText('personas.csv')).not.toBeInTheDocument());
    expect(screen.getByText('carreras.csv')).toBeInTheDocument();
  });

  it('shows the filtered empty state when the search matches nothing', async () => {
    servePage([batch({ files: [PERSONS_FILE] })]);
    renderList();
    await screen.findByText('personas.csv');

    await userEvent.type(screen.getByRole('searchbox'), 'zzz');

    expect(await screen.findByText('Ninguna importación coincide')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Limpiar búsqueda' }));
    expect(await screen.findByText('personas.csv')).toBeInTheDocument();
  });

  it('shows an empty state with an icon when there are no imports', async () => {
    servePage([]);
    renderList();

    expect(await screen.findByText('Todavía no hay importaciones')).toBeInTheDocument();
    expect(screen.queryByText('📥')).not.toBeInTheDocument();
    expect(screen.getByTestId('empty-state-tile').querySelector('svg')).not.toBeNull();
  });

  it('opens the import when the row is clicked', async () => {
    servePage([batch({ id: 7, files: [PERSONS_FILE] })]);
    renderList();

    const row = (await screen.findByText('personas.csv')).closest('tr');

    expect(within(row).getByRole('link', { name: 'Abrir importación Carga inicial 2026' })).toHaveAttribute('href', '/director/importacion-inicial/7');
  });
});

describe('DataImportDetailPage', () => {
  it('offers every backend block in dependency order, with review disabled until a file is loaded', async () => {
    serveBatch(batch());
    renderDetail();
    expect(await screen.findByTestId('block-PERSONS')).toBeInTheDocument();
    expect(screen.queryByText('Próximamente')).not.toBeInTheDocument();
    const order = ['PERSONS', 'PROGRAMS', 'SUBJECTS', 'CURRICULUM', 'PREREQUISITES', 'TERMS', 'SECTIONS', 'PROGRAM_ENROLLMENTS', 'SECTION_ENROLLMENTS', 'GRADE_ITEMS', 'ATTENDANCES', 'GRADUATIONS', 'MIRROR_PAYERS'];
    const rendered = screen.getAllByTestId(/^block-/).map((item) => item.getAttribute('data-testid').replace('block-', ''));
    expect(rendered).toEqual(order);
    expect(screen.getByText('Períodos lectivos')).toBeInTheDocument();
    expect(screen.getByText('Notas por examen y parcial')).toBeInTheDocument();
    expect(screen.getByText('Asistencia por clase')).toBeInTheDocument();
    expect(screen.getByText('Egresos')).toBeInTheDocument();
    expect(screen.getByText('Alumnos que pagan por fuera')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Revisar archivos' })).toBeDisabled();
  });

  it('uploads a csv file to a non-persons block with the same flow', async () => {
    let uploaded = null;
    serveBatch(batch());
    server.use(
      http.post(`${API}/data-imports/5/files/TERMS`, async () => {
        uploaded = 'TERMS';
        const after = batch({ status: 'FILES_UPLOADED', files: [{ ...PERSONS_FILE, entityType: 'TERMS', originalName: 'periodos.csv' }] });
        serveBatch(after);
        return HttpResponse.json(after);
      }),
    );
    renderDetail();
    const input = await screen.findByLabelText('Archivo de Períodos lectivos');
    await userEvent.upload(input, new File(['year\n2026'], 'periodos.csv', { type: 'text/csv' }));
    await waitFor(() => expect(uploaded).toBe('TERMS'));
    expect(await screen.findByText('periodos.csv')).toBeInTheDocument();
  });

  it('uploads a csv file to the persons block', async () => {
    let uploaded = null;
    serveBatch(batch());
    server.use(
      http.post(`${API}/data-imports/5/files/PERSONS`, async () => {
        uploaded = 'PERSONS';
        const after = batch({ status: 'FILES_UPLOADED', files: [PERSONS_FILE] });
        serveBatch(after);
        return HttpResponse.json(after);
      }),
    );
    renderDetail();
    const input = await screen.findByLabelText('Archivo de Personas');
    await userEvent.upload(input, new File(['dni\n1'], 'personas.csv', { type: 'text/csv' }));
    await waitFor(() => expect(uploaded).toBe('PERSONS'));
    expect(await screen.findByText('personas.csv')).toBeInTheDocument();
  });

  it('blocks the import when the review found errors and lists them', async () => {
    serveBatch(
      batch({
        status: 'VALIDATION_FAILED',
        files: [PERSONS_FILE],
        counters: [{ entityType: 'PERSONS', rowsByStatus: { VALID: 118, ERROR: 2 } }],
      }),
    );
    server.use(
      http.get(`${API}/data-imports/5/errors`, () =>
        HttpResponse.json({
          items: [
            { code: 'EMAIL_ALREADY_REGISTERED', column: 'email', entityType: 'PERSONS', message: 'El mail ya está registrado', rowNumber: 7, rowStatus: 'ERROR' },
          ],
          page: 0,
          size: 50,
          totalElements: 1,
        }),
      ),
    );
    renderDetail();
    expect(await screen.findByText('El mail ya está registrado')).toBeInTheDocument();
    expect(screen.getByTestId('count-ERROR')).toHaveTextContent('2');
    expect(screen.getByRole('button', { name: 'Importar' })).toBeDisabled();
  });

  it('commits only after the confirmation and shows the report', async () => {
    let committedBody = null;
    const validated = batch({
      status: 'VALIDATED',
      files: [PERSONS_FILE],
      counters: [{ entityType: 'PERSONS', rowsByStatus: { VALID: 120 } }],
    });
    serveBatch(validated);
    server.use(
      http.post(`${API}/data-imports/5/commit`, async ({ request }) => {
        committedBody = await request.json();
        serveBatch(batch({ status: 'COMMITTED', files: [PERSONS_FILE], counters: [{ entityType: 'PERSONS', rowsByStatus: { COMMITTED: 120 } }] }));
        return HttpResponse.json(batch({ status: 'COMMITTED', files: [PERSONS_FILE], counters: [{ entityType: 'PERSONS', rowsByStatus: { COMMITTED: 120 } }] }));
      }),
    );
    renderDetail();
    await userEvent.click(await screen.findByRole('button', { name: 'Importar' }));
    expect(committedBody).toBeNull();
    const dialog = await screen.findByRole('alertdialog');
    expect(dialog).toHaveTextContent('Se van a crear 120 personas');
    await userEvent.click(within(dialog).getByRole('button', { name: 'Importar' }));
    await waitFor(() => expect(committedBody).toEqual({ onlyValidRows: false }));
    expect(await screen.findByTestId('report-COMMITTED')).toHaveTextContent('120');
  });

  it('shows the progress panel while the batch is committing', async () => {
    serveBatch(
      batch({
        status: 'COMMITTING',
        files: [PERSONS_FILE],
        counters: [{ entityType: 'PERSONS', rowsByStatus: { COMMITTED: 60, VALID: 60 } }],
      }),
    );
    renderDetail();
    expect(await screen.findByTestId('import-progress-done')).toHaveTextContent('60');
    expect(screen.getByText('Procesando…')).toBeInTheDocument();
    expect(screen.getByTestId('import-progress-done').closest('[aria-busy="true"]')).not.toBeNull();
    expect(screen.getByRole('progressbar', { name: 'Personas' })).toHaveAttribute('aria-valuenow', '50');
  });
});
