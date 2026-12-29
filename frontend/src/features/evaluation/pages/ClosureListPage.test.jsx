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
  server.use(http.get('http://localhost:8080/terms', () => HttpResponse.json([termFixture({ id: 5, description: '1.er cuatrimestre 2026' }), termFixture({ id: 6, description: '2.º cuatrimestre 2026' })])));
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
  it('showsTheSubtitleAndNoTitleHelp', async () => {
    mockClosureList(server, () => closureListPage(threeItems()));
    renderList();

    expect(await screen.findByText('Notas finales de cada comisión: revisalas y aprobá el cierre.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Qué es esta pantalla' })).not.toBeInTheDocument();
  });

  it('showsBackendCountsInTheSegmentedFilterWithTheCanvasNames', async () => {
    mockClosureList(server, () => closureListPage(threeItems(), { counts: { all: 14, teacherConfirmed: 4, draftAvailable: 6, closed: 3, reopened: 1 } }));
    renderList();

    expect(await screen.findByRole('button', { name: 'Para cerrar 4' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Con pendientes 6' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Cerradas 3' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reabiertas 1' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /^Todas/ })).not.toBeInTheDocument();
  });

  it('rendersTheCanvasColumnsAndOnePillPerRow', async () => {
    mockClosureList(server, () => closureListPage(threeItems()));
    renderList();

    const row = (await screen.findByRole('rowheader', { name: /Teorías Socioculturales/ })).closest('tr');
    ['Comisión', 'Docente', 'Término', 'Alumnos', 'Notas cargadas', 'Estado'].forEach((name) => {
      expect(screen.getByRole('columnheader', { name: new RegExp(name) })).toBeInTheDocument();
    });
    expect(within(row).getAllByText('Lista para cerrar')).toHaveLength(1);
    expect(within(row).getByText('E. Staib')).toBeInTheDocument();
    expect(within(row).getByText('1.er cuatrimestre 2026')).toBeInTheDocument();
    expect(within(row).getByText('32')).toBeInTheDocument();
    expect(within(row).getByText('24 de 32')).toBeInTheDocument();
  });

  it('countsGradedStudentsWithAFinalGradeOverTheCountedStudents', async () => {
    mockClosureList(server, () =>
      closureListPage([
        closureListItem({ sectionId: 101, subjectName: 'Teorías Socioculturales', studentCount: 32, gradedCount: 0 }),
        closureListItem({ sectionId: 102, closureId: 32, subjectName: 'Historia Argentina', studentCount: 32, gradedCount: 32 }),
      ]),
    );
    renderList();

    const ungradedRow = (await screen.findByRole('rowheader', { name: /Teorías Socioculturales/ })).closest('tr');
    const gradedRow = screen.getByRole('rowheader', { name: /Historia Argentina/ }).closest('tr');
    expect(within(ungradedRow).getByText('0 de 32')).toBeInTheDocument();
    expect(within(gradedRow).getByText('32 de 32')).toBeInTheDocument();
  });

  it('showsTheRangeFooterWithTheBackendTotal', async () => {
    mockClosureList(server, () => closureListPage(threeItems(), { totalElements: 25 }));
    renderList();

    expect(await screen.findByText('Mostrando 1–10 de 25')).toBeInTheDocument();
  });

  it('choosingASegmentFiltersByStatusThroughTheUrlAndTogglesBack', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems()));
    renderList();
    await screen.findByRole('button', { name: 'Cerradas 1' });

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

    await screen.findByRole('button', { name: 'Reabiertas 0' });

    expect(requests[0]).toEqual({ status: 'REOPENED', termId: '5', q: 'salud', page: '1', size: '10' });
    expect(screen.getByRole('button', { name: 'Reabiertas 0' })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByRole('searchbox')).toHaveValue('salud');
  });

  it('filtersByTermFromTheTermColumnHeaderAndResetsThePage', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems(), { totalElements: 25 }));
    renderList('/administrativo/cierres-de-comision?page=3');
    await screen.findByRole('button', { name: 'Para cerrar 1' });
    expect(screen.queryByRole('combobox', { name: 'Término' })).not.toBeInTheDocument();

    await userEvent.click(await screen.findByRole('button', { name: /Filtrar por término/ }));
    await userEvent.click(await screen.findByRole('checkbox', { name: /1\.er cuatrimestre 2026/ }));

    await waitFor(() => expect(requests.at(-1)).toMatchObject({ termId: '5', page: '0' }));
  });

  it('filtersByStatusFromTheStatusColumnHeaderAndSharesTheSegmentedFilter', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems()));
    renderList();
    await screen.findByRole('button', { name: 'Cerradas 1' });

    await userEvent.click(await screen.findByRole('button', { name: /Filtrar por estado/ }));
    await userEvent.click(await screen.findByRole('checkbox', { name: /^Cerrada/ }));

    await waitFor(() => expect(requests.at(-1)).toMatchObject({ status: 'CLOSED', page: '0' }));
    expect(screen.getByTestId('location')).toHaveTextContent('?status=CLOSED');
    expect(screen.getByRole('button', { name: 'Cerradas 1' })).toHaveAttribute('aria-pressed', 'true');
  });

  it('filtersByCommissionTextFromItsColumnHeaderAndResetsThePage', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems(), { totalElements: 25 }));
    renderList('/administrativo/cierres-de-comision?page=3');
    await screen.findByRole('button', { name: 'Para cerrar 1' });

    await userEvent.click(screen.getByRole('button', { name: /Filtrar por comisión/ }));
    await userEvent.type(await screen.findByRole('searchbox', { name: 'Buscar en comisión' }), 'salud');

    await waitFor(() => expect(requests.at(-1)).toMatchObject({ commission: 'salud', page: '0' }));
    expect(screen.getByTestId('location')).toHaveTextContent('commission=salud');
  });

  it('filtersByInstructorTextFromItsColumnHeader', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems()));
    renderList();
    await screen.findByRole('button', { name: 'Para cerrar 1' });

    await userEvent.click(screen.getByRole('button', { name: /Filtrar por docente/ }));
    await userEvent.type(await screen.findByRole('searchbox', { name: 'Buscar en docente' }), 'staib');

    await waitFor(() => expect(requests.at(-1)).toMatchObject({ instructor: 'staib', page: '0' }));
  });

  it('filtersByStudentRangeFromItsColumnHeader', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems()));
    renderList();
    await screen.findByRole('button', { name: 'Para cerrar 1' });

    await userEvent.click(screen.getByRole('button', { name: /Filtrar por alumnos/ }));
    await userEvent.type(await screen.findByRole('spinbutton', { name: 'alumnos: desde' }), '10');
    await userEvent.type(screen.getByRole('spinbutton', { name: 'alumnos: hasta' }), '40');

    await waitFor(() => expect(requests.at(-1)).toMatchObject({ minStudents: '10', maxStudents: '40', page: '0' }));
  });

  it('readsTheColumnFiltersFromTheUrlAndClearsThemAll', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems()));
    renderList('/administrativo/cierres-de-comision?commission=salud&instructor=staib&minStudents=10&maxStudents=abc');
    await screen.findByRole('button', { name: 'Para cerrar 1' });

    expect(requests[0]).toEqual({ commission: 'salud', instructor: 'staib', minStudents: '10', page: '0', size: '10' });
    expect(screen.getByRole('button', { name: 'Filtrar por comisión (filtro activo)' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Filtrar por alumnos (filtro activo)' })).toBeInTheDocument();

    await userEvent.click(screen.getByRole('button', { name: /Limpiar/ }));

    await waitFor(() => expect(requests.at(-1)).toEqual({ page: '0', size: '10' }));
  });

  it('sortsByCommissionAndStudentsFromTheirHeaders', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems()));
    renderList();
    await screen.findByRole('button', { name: 'Para cerrar 1' });

    await userEvent.click(screen.getByRole('button', { name: 'Comisión' }));
    await waitFor(() => expect(requests.at(-1)).toMatchObject({ sort: 'COMMISSION' }));

    await userEvent.click(screen.getByRole('button', { name: 'Alumnos' }));
    await waitFor(() => expect(requests.at(-1)).toMatchObject({ sort: 'STUDENTS' }));
  });

  it('readsTheSortFromTheUrlAndMarksTheHeader', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems()));
    renderList('/administrativo/cierres-de-comision?sort=STUDENTS&descending=true');

    await screen.findByRole('button', { name: 'Para cerrar 1' });

    expect(requests[0]).toMatchObject({ sort: 'STUDENTS', descending: 'true' });
    expect(screen.getByRole('columnheader', { name: /Alumnos/ })).toHaveAttribute('aria-sort', 'descending');
  });

  it('sortingAColumnHeaderSendsTheSortAndKeepsItInTheUrl', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems()));
    renderList();
    await screen.findByRole('button', { name: 'Para cerrar 1' });

    await userEvent.click(screen.getByRole('button', { name: /Docente/ }));

    await waitFor(() => expect(requests.at(-1)).toMatchObject({ sort: 'INSTRUCTOR', page: '0' }));
    expect(requests.at(-1).descending).toBeUndefined();
    expect(screen.getByTestId('location')).toHaveTextContent('sort=INSTRUCTOR');
  });

  it('searchPlaceholderMentionsTheInstructor', async () => {
    mockClosureList(server, () => closureListPage(threeItems()));
    renderList();
    await screen.findByRole('button', { name: 'Para cerrar 1' });

    expect(screen.getByPlaceholderText('Buscar por comisión o docente')).toBeInTheDocument();
  });

  it('showsTheSectionCodeInEachRow', async () => {
    mockClosureList(server, () => closureListPage([closureListItem({ code: 'DM01-2026A-01' })]));
    renderList();

    const row = (await screen.findByRole('rowheader', { name: /Teorías Socioculturales/ })).closest('tr');
    expect(within(row).getByText('DM01-2026A-01')).toBeInTheDocument();
  });

  it('searchingByTextSendsTheQuery', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems()));
    renderList();
    await screen.findByRole('button', { name: 'Para cerrar 1' });

    await userEvent.type(screen.getByRole('searchbox'), 'ética');

    await waitFor(() => expect(requests.at(-1)).toMatchObject({ q: 'ética' }));
  });

  it('offersCloseCommissionOnlyOnRowsReadyToClose', async () => {
    mockClosureList(server, () => closureListPage(threeItems()));
    renderList('/director/cierres-de-comision', 'director');

    const readyRow = (await screen.findByRole('rowheader', { name: /Teorías Socioculturales/ })).closest('tr');
    const close = within(readyRow).getByRole('link', { name: 'Cerrar comisión' });
    expect(close).toHaveAttribute('href', '/director/cierre-de-comision/101?type=PROGRAM');
    expect(screen.getAllByRole('link', { name: 'Cerrar comisión' })).toHaveLength(1);
  });

  it('linksTheSubjectToItsSheetAndLabelsClosedRowsAsReport', async () => {
    mockClosureList(server, () => closureListPage(threeItems()));
    renderList('/director/cierres-de-comision', 'director');

    const open = await screen.findByRole('link', { name: 'Abrir planilla de Teorías Socioculturales, Comisión A · Mañana' });
    expect(open).toHaveAttribute('href', '/director/cierre-de-comision/101?type=PROGRAM');
    const viewReport = screen.getByRole('link', { name: /Abrir acta de Ética Profesional/ });
    expect(viewReport).toHaveAttribute('href', '/director/cierre-de-comision/109?type=PROGRAM');
  });

  it('rendersCardsOnMobileWithSortAndFilterAndTheCloseButton', async () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({ matches: true, addEventListener() {}, removeEventListener() {} }));
    mockClosureList(server, () => closureListPage(threeItems()));
    renderList();

    expect(await screen.findByRole('button', { name: 'Ordenar y filtrar' })).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
    expect(await screen.findByRole('link', { name: 'Cerrar comisión' })).toBeInTheDocument();
    expect(screen.getByText('Pendiente del docente')).toBeInTheDocument();
  });

  it('pagesThroughTheBackendTotal', async () => {
    const requests = mockClosureList(server, () => closureListPage(threeItems(), { totalElements: 25 }));
    renderList();
    await screen.findByText('Página 1 de 3');

    await userEvent.click(screen.getByRole('button', { name: /Siguiente/ }));

    await waitFor(() => expect(requests.at(-1)).toMatchObject({ page: '1' }));
    expect(await screen.findByText('Página 2 de 3')).toBeInTheDocument();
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

  it('showsTheForbiddenMessageWithoutRetryWhenTheServerAnswers403', async () => {
    server.use(http.get(closureListPath, () => new HttpResponse(null, { status: 403 })));
    renderList();

    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Reintentar' })).not.toBeInTheDocument();
  });

  it('showsTheFirstInstructorWithTheRest', async () => {
    mockClosureList(server, () =>
      closureListPage([pendingClosureListItem({ instructorNames: ['A. Pérez', 'B. Gómez', 'C. Díaz'] })]),
    );
    renderList();

    const row = (await screen.findByRole('rowheader', { name: /Psicología Social/ })).closest('tr');

    expect(within(row).getByText('A. Pérez +2')).toBeInTheDocument();
    expect(within(row).getByText('Pendiente del docente')).toBeInTheDocument();
  });

  it('showsTheInitialEmptyStateWhenThereAreNoClosures', async () => {
    mockClosureList(server, () => closureListPage([], { counts: { all: 0, teacherConfirmed: 0, draftAvailable: 0, closed: 0, reopened: 0 } }));
    renderList();

    expect(await screen.findByText('Todavía no hay cierres de comisión')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Limpiar filtros' })).not.toBeInTheDocument();
  });

  it('showsTheFilteredEmptyStateWhenNothingMatches', async () => {
    mockClosureList(server, () => closureListPage([], { counts: { all: 0, teacherConfirmed: 0, draftAvailable: 0, closed: 0, reopened: 0 } }));
    renderList('/administrativo/cierres-de-comision?q=zzz');

    expect(await screen.findByText('Ninguna comisión coincide')).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: 'Limpiar filtros' }).length).toBeGreaterThan(0);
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
