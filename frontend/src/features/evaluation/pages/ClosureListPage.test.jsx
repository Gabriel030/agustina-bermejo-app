import { afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes, useLocation } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { termFixture } from '@/test/fixtures/terms';
import {
  closedClosureListItem,
  closureListItem,
  closureListPage,
  closureListPath,
  mockClosureList,
  pendingClosureListItem,
} from '@/test/fixtures/closureList';
import { ClosureListPage } from './ClosureListPage';

function LocationProbe() {
  const location = useLocation();
  return <output data-testid="location">{`${location.pathname}${location.search}`}</output>;
}

function renderList(route = '/administrativo/cierres-de-comision', role = 'administrativo') {
  server.use(http.get('http://localhost:8080/terms', () => HttpResponse.json([termFixture({ id: 5, description: '1.er cuatrimestre 2026' })])));
  return renderWithProviders(
    <>
      <Routes>
        <Route path="/:role/cierres-de-comision" element={<ClosureListPage role={role} />} />
      </Routes>
      <LocationProbe />
    </>,
    { route },
  );
}

const threeItems = () => [closureListItem(), pendingClosureListItem(), closedClosureListItem()];

afterEach(() => {
  vi.restoreAllMocks();
});

describe('ClosureListPage', () => {
  it('showsBackendCountsInTheSegmentedFilterAndOnePillPerRow', async () => {
    mockClosureList(server, () => closureListPage(threeItems(), { counts: { all: 14, teacherConfirmed: 4, draftAvailable: 6, closed: 3, reopened: 1 } }));
    renderList();

    expect(await screen.findByRole('button', { name: 'Todas 14' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Para aprobar 4' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Pendientes 6' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Cerradas 3' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reabiertas 1' })).toBeInTheDocument();
    const row = screen.getByRole('rowheader', { name: /Teorías Socioculturales/ }).closest('tr');
    expect(within(row).getAllByText('Confirmada por el docente')).toHaveLength(1);
    expect(within(row).getByText('1.er cuatrimestre 2026')).toBeInTheDocument();
  });

  it('choosingASegmentFiltersByStatusThroughTheUrlAndTogglesBack', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems()));
    renderList();
    await screen.findByRole('button', { name: 'Todas 3' });

    await userEvent.click(screen.getByRole('button', { name: 'Cerradas 1' }));

    await waitFor(() => expect(requests.at(-1)).toMatchObject({ status: 'CLOSED', page: '0', size: '10' }));
    expect(screen.getByTestId('location')).toHaveTextContent('?status=CLOSED');
    expect(screen.getByRole('button', { name: 'Cerradas 1' })).toHaveAttribute('aria-pressed', 'true');

    await userEvent.click(screen.getByRole('button', { name: 'Cerradas 1' }));

    await waitFor(() => expect(requests.at(-1)).not.toHaveProperty('status'));
    expect(screen.getByTestId('location')).not.toHaveTextContent('status');
  });

  it('readsTheFiltersFromTheUrlAndSendsThemToTheBackend', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems()));
    renderList('/administrativo/cierres-de-comision?status=REOPENED&termId=5&q=salud&page=2');

    await screen.findByRole('button', { name: 'Todas 3' });

    expect(requests[0]).toEqual({ status: 'REOPENED', termId: '5', q: 'salud', page: '1', size: '10' });
    expect(screen.getByRole('button', { name: 'Reabiertas 0' })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByRole('searchbox')).toHaveValue('salud');
  });

  it('choosingATermFiltersByItAndResetsThePage', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems(), { totalElements: 25 }));
    renderList('/administrativo/cierres-de-comision?page=3');
    await screen.findByRole('button', { name: 'Todas 3' });
    await screen.findByRole('option', { name: '1.er cuatrimestre 2026' });

    await userEvent.selectOptions(screen.getByRole('combobox', { name: 'Término' }), '5');

    await waitFor(() => expect(requests.at(-1)).toMatchObject({ termId: '5', page: '0' }));
  });

  it('showsTheSectionCodeInEachRow', async () => {
    mockClosureList(server, () => closureListPage([closureListItem({ code: 'DM01-2026A-01' })]));
    renderList();

    const row = (await screen.findByRole('rowheader', { name: /Teorías Socioculturales/ })).closest('tr');
    expect(within(row).getByText('DM01-2026A-01')).toBeInTheDocument();
  });

  it('searchingByTextSendsTheQueryAndClearFiltersRestoresTheList', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems()));
    renderList();
    await screen.findByRole('button', { name: 'Todas 3' });
    expect(screen.queryByRole('button', { name: 'Limpiar filtros' })).not.toBeInTheDocument();

    await userEvent.type(screen.getByRole('searchbox'), 'ética');

    await waitFor(() => expect(requests.at(-1)).toMatchObject({ q: 'ética' }));
    await userEvent.click(await screen.findByRole('button', { name: 'Limpiar filtros' }));

    await waitFor(() => expect(requests.at(-1)).not.toHaveProperty('q'));
    expect(screen.getByRole('searchbox')).toHaveValue('');
  });

  it('rendersOneCardPerRowOnMobileWithStatusStatsAndTheSheetLink', async () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    mockClosureList(server, () => closureListPage([...threeItems()]));
    renderList();

    await screen.findByRole('link', { name: 'Abrir planilla de Teorías Socioculturales, Comisión A · Mañana' });
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
    expect(screen.getAllByRole('article')).toHaveLength(3);
    expect(screen.getAllByText('Alumnos')).toHaveLength(3);
    expect(screen.getAllByText('Promocionan')).toHaveLength(3);
    expect(screen.getAllByText('A revisar')).toHaveLength(3);
    expect(screen.getAllByRole('link')).toHaveLength(3);
  });

  it('explainsTheDashesOnceInTheMobileCardOfAPendingClosure', async () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    mockClosureList(server, () => closureListPage([pendingClosureListItem()]));
    renderList();

    const card = (await screen.findByRole('article'));

    expect(within(card).getAllByText('—')).toHaveLength(2);
    expect(within(card).getAllByText('— se completa cuando el docente entrega la planilla.')).toHaveLength(1);
    expect(within(card).getByText('Pendiente del docente')).toBeInTheDocument();
  });

  it('doesNotForceAHorizontalMinimumWidthOnDesktop', async () => {
    mockClosureList(server, () => closureListPage(threeItems()));
    renderList();

    await screen.findByRole('table');
    expect(screen.getByRole('table').style.minWidth).not.toBe('1160px');
  });

  it('pagesThroughTheBackendTotal', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems(), { totalElements: 25 }));
    renderList();
    await screen.findByText('Página 1 de 3');

    await userEvent.click(screen.getByRole('button', { name: /Siguiente/ }));

    await waitFor(() => expect(requests.at(-1)).toMatchObject({ page: '1' }));
    expect(await screen.findByText('Página 2 de 3')).toBeInTheDocument();
  });

  it('linksTheSubjectToItsSheetAndLabelsClosedRowsAsReportAndHasNoPerRowActionButtons', async () => {
    mockClosureList(server, () => closureListPage(threeItems()));
    renderList('/director/cierres-de-comision', 'director');

    const open = await screen.findByRole('link', { name: 'Abrir planilla de Teorías Socioculturales, Comisión A · Mañana' });
    expect(open).toHaveAttribute('href', '/director/cierre-de-comision/101?type=PROGRAM');
    const viewReport = screen.getByRole('link', { name: /Abrir acta de Ética Profesional/ });
    expect(viewReport).toHaveAttribute('href', '/director/cierre-de-comision/109?type=PROGRAM');
    expect(screen.queryByRole('link', { name: /^Ver acta/ })).not.toBeInTheDocument();
    expect(screen.queryByText('Abrir planilla')).not.toBeInTheDocument();
    const closedRow = screen.getByRole('rowheader', { name: /Ética Profesional/ }).closest('tr');
    expect(within(closedRow).getByText('ACTA-2026-0042')).toBeInTheDocument();
    expect(within(closedRow).getByText('Libro L28 · Folio 93')).toBeInTheDocument();
  });

  it('clickingAnywhereOnARowOpensItsSheet', async () => {
    mockClosureList(server, () => closureListPage(threeItems()));
    server.use(http.get('http://localhost:8080/terms', () => HttpResponse.json([])));
    renderWithProviders(
      <>
        <Routes>
          <Route path="/:role/cierres-de-comision" element={<ClosureListPage role="director" />} />
          <Route path="/:role/cierre-de-comision/:id" element={<LocationProbe />} />
        </Routes>
      </>,
      { route: '/director/cierres-de-comision' },
    );
    const row = (await screen.findByRole('rowheader', { name: /Psicología Social/ })).closest('tr');

    await userEvent.click(within(row).getByText('Pendiente del docente'));

    expect(await screen.findByTestId('location')).toHaveTextContent('/director/cierre-de-comision/106?type=PROGRAM');
  });

  it('showsRelativeDatesWithTheFullDateInTheTitle', async () => {
    const yesterday = new Date(Date.now() - 86400000);
    const iso = `${yesterday.getFullYear()}-${String(yesterday.getMonth() + 1).padStart(2, '0')}-${String(yesterday.getDate()).padStart(2, '0')}T10:00:00`;
    mockClosureList(server, () => closureListPage([closureListItem({ statusDate: iso })]));
    renderList();

    const news = await screen.findByText('ayer');

    expect(news.tagName).toBe('TIME');
    expect(news).toHaveAttribute('title', expect.stringMatching(/ de \d{4} a las 10:00 h$/));
  });

  it('showsTheForbiddenMessageWithoutRetryWhenTheServerAnswers403', async () => {
    server.use(http.get(closureListPath, () => new HttpResponse(null, { status: 403 })));
    renderList();

    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Reintentar' })).not.toBeInTheDocument();
  });

  it('keepsThePageDescriptionAndSortNoteInsideTheTitleHelpInsteadOfInline', async () => {
    mockClosureList(server, () => closureListPage(threeItems()));
    renderList();
    await screen.findByRole('button', { name: 'Todas 3' });

    expect(screen.queryByText(/Ordenadas/)).not.toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Qué es esta pantalla' }));

    expect(await screen.findByText(/Ordenadas: las confirmadas por el docente primero/)).toBeInTheDocument();
  });

  it('showsDashesForPendingRowsWithoutSnapshotAndTheFirstInstructorWithTheRest', async () => {
    mockClosureList(server, () =>
      closureListPage([pendingClosureListItem({ instructorNames: ['A. Pérez', 'B. Gómez', 'C. Díaz'] })]),
    );
    renderList();

    const row = (await screen.findByRole('rowheader', { name: /Psicología Social/ })).closest('tr');

    expect(within(row).getByText('A. Pérez +2')).toBeInTheDocument();
    expect(within(row).getByText('Pendiente del docente')).toBeInTheDocument();
    expect(within(row).getByText('sin entregar')).toBeInTheDocument();
    expect(within(row).getAllByText('—').length).toBeGreaterThanOrEqual(3);
  });

  it('showsTheEmptyStateWhenNothingMatches', async () => {
    mockClosureList(server, () => closureListPage([], { counts: { all: 0, teacherConfirmed: 0, draftAvailable: 0, closed: 0, reopened: 0 } }));
    renderList('/administrativo/cierres-de-comision?q=zzz');

    expect(await screen.findByText('Ninguna comisión coincide con la búsqueda')).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: 'Limpiar filtros' })).toHaveLength(1);
  });

  it('showsTheInitialEmptyStateWhenThereAreNoFiltersAndNoData', async () => {
    mockClosureList(server, () => closureListPage([], { counts: { all: 0, teacherConfirmed: 0, draftAvailable: 0, closed: 0, reopened: 0 } }));
    renderList();

    expect(await screen.findByText('Todavía no hay cierres de comisión')).toBeInTheDocument();
    expect(screen.queryByText(/coincide con la búsqueda/)).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Limpiar filtros' })).not.toBeInTheDocument();
  });

  it('showsTheLoadErrorWithRetry', async () => {
    server.use(http.get(closureListPath, () => new HttpResponse(null, { status: 500 })));
    renderList();

    expect(await screen.findByText('No pudimos cargar los cierres de comisión')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });
});
