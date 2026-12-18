import { afterEach, describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes, useLocation } from 'react-router-dom';
import { axe } from '@/test/axe';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { useCompactViewport, restoreViewport } from '@/test/compactViewport';
import { errorBody } from '@/test/fixtures/errors';
import { attendanceRiskCount, attendanceRiskItem, attendanceRiskPage } from '@/test/fixtures/attendanceRisk';
import { AttendanceRiskListPage } from './AttendanceRiskListPage';

const API = 'http://localhost:8080';
const LIST_URL = `${API}/analytics/attendance-risk`;
const COUNT_URL = `${API}/analytics/attendance-risk/count`;

function LocationProbe() {
  const location = useLocation();
  return <output data-testid="location">{`${location.pathname}${location.search}`}</output>;
}

function mockListing({ items = [attendanceRiskItem()], totalElements, count = attendanceRiskCount(), listStatus = 200 } = {}) {
  const listRequests = [];
  server.use(
    http.get(LIST_URL, ({ request }) => {
      const params = Object.fromEntries(new URL(request.url).searchParams);
      listRequests.push(params);
      if (listStatus !== 200) return HttpResponse.json(errorBody(listStatus === 403 ? 'FORBIDDEN' : 'INTERNAL_ERROR'), { status: listStatus });
      return HttpResponse.json(attendanceRiskPage(items, totalElements === undefined ? {} : { totalElements }));
    }),
    http.get(COUNT_URL, () => HttpResponse.json(count)),
  );
  return listRequests;
}

function renderPage(role = 'director', route = `/${role}/asistencia/en-riesgo`) {
  return renderWithProviders(
    <>
      <Routes>
        <Route path="/:role/asistencia/en-riesgo" element={<AttendanceRiskListPage />} />
      </Routes>
      <LocationProbe />
    </>,
    { route },
  );
}

afterEach(() => {
  restoreViewport();
});

describe('AttendanceRiskListPage', () => {
  it.each(['director', 'administrativo', 'subdirector', 'preceptor'])('linksEachStudentToTheirDetailForThe%sRole', async (role) => {
    mockListing();
    renderPage(role, `/${role}/asistencia/en-riesgo`);

    const link = await screen.findByRole('link', { name: 'Ver detalle de Gómez, Lucía, Matemática I' });
    expect(link).toHaveAttribute('href', `/${role}/alumnos/31`);
  });

  it('showsPercentagesWithoutDecimalsAndTheClassCountAsText', async () => {
    mockListing();
    renderPage();

    const row = (await screen.findByRole('link', { name: /Ver detalle de Gómez, Lucía/ })).closest('tr');
    expect(within(row).getByText('3 de 8 clases · 38 % · máx. 25 %')).toBeInTheDocument();
    expect(within(row).getByText('DNI 40.111.222')).toBeInTheDocument();
    expect(within(row).getByText('Tecnicatura en Programación')).toBeInTheDocument();
    expect(within(row).getByText('08/09/2025')).toBeInTheDocument();
    expect(within(row).queryByText('Inasistencias')).not.toBeInTheDocument();
  });

  it('keepsOneProgressBarMagnitudeForTheAbsenceShare', async () => {
    mockListing();
    renderPage();

    const bar = await screen.findByRole('progressbar', { name: 'Inasistencias' });
    expect(bar).toHaveAttribute('aria-valuenow', '38');
    expect(bar).toHaveAttribute('aria-valuetext', '38 %');
  });

  it('filtersByRiskStatusThroughTheUrlAndTogglesItOff', async () => {
    const requests = mockListing();
    renderPage();

    await userEvent.click(await screen.findByRole('button', { name: /^Superaron el máximo/ }));

    await waitFor(() => expect(requests.at(-1)).toMatchObject({ status: 'FREE', page: '0', size: '100' }));
    expect(screen.getByTestId('location')).toHaveTextContent('?status=FREE');
    expect(screen.getByRole('button', { name: /^Superaron el máximo/ })).toHaveAttribute('aria-pressed', 'true');

    await userEvent.click(screen.getByRole('button', { name: /^Superaron el máximo/ }));
    await waitFor(() => expect(requests.at(-1)).not.toHaveProperty('status'));
    expect(screen.getByTestId('location')).not.toHaveTextContent('status=');
  });

  it('fetchesEveryPageOfTheListingAndPaginatesTenRowsOnTheClient', async () => {
    const requests = [];
    server.use(
      http.get(LIST_URL, ({ request }) => {
        const params = Object.fromEntries(new URL(request.url).searchParams);
        requests.push(params);
        const first = Number(params.page) * 100;
        const items = Array.from({ length: Math.min(100, 120 - first) }, (_, index) => attendanceRiskItem({ enrollmentId: first + index + 1, studentId: first + index + 1 }));
        return HttpResponse.json(attendanceRiskPage(items, { totalElements: 120 }));
      }),
      http.get(COUNT_URL, () => HttpResponse.json(attendanceRiskCount({ total: 120 }))),
    );
    renderPage();

    expect(await screen.findByText('Mostrando 1–10 de 120')).toBeInTheDocument();
    expect(requests.map((request) => request.page).sort()).toEqual(['0', '1']);
    await userEvent.click(screen.getByRole('button', { name: 'Siguiente →' }));
    expect(await screen.findByText('Mostrando 11–20 de 120')).toBeInTheDocument();
  });

  it('warnsWhenThereAreMoreStudentsThanTheListingCanLoad', async () => {
    server.use(
      http.get(LIST_URL, () => HttpResponse.json(attendanceRiskPage([attendanceRiskItem()], { totalElements: 1200 }))),
      http.get(COUNT_URL, () => HttpResponse.json(attendanceRiskCount({ total: 1200 }))),
    );
    renderPage();

    expect(await screen.findByText(/Hay más alumnos en riesgo de los que se pueden mostrar juntos/)).toBeInTheDocument();
  });

  it('searchesByStudentOrSubjectOutsideTheTable', async () => {
    mockListing({
      items: [
        attendanceRiskItem(),
        attendanceRiskItem({ enrollmentId: 502, studentId: 32, firstName: 'Marcos', lastName: 'Ibarra', documentNumber: '38222333', subjectName: 'Álgebra' }),
      ],
    });
    renderPage();
    await screen.findByRole('link', { name: 'Ver detalle de Gómez, Lucía, Matemática I' });

    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar por alumno o materia' }), 'álgebra');

    await waitFor(() => expect(screen.queryByRole('link', { name: /Gómez, Lucía/ })).not.toBeInTheDocument());
    expect(screen.getByRole('link', { name: 'Ver detalle de Ibarra, Marcos, Álgebra' })).toBeInTheDocument();
    expect(screen.getByText('Mostrando 1–1 de 1')).toBeInTheDocument();
  });

  it('hasNoLooseProgramOrTermSelectorsNorStudentCount', async () => {
    mockListing();
    renderPage();
    await screen.findByRole('link', { name: 'Ver detalle de Gómez, Lucía, Matemática I' });

    expect(screen.queryByRole('combobox')).not.toBeInTheDocument();
    expect(screen.queryByText('1 alumno')).not.toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: /Carrera/ })).toBeInTheDocument();
  });

  it('opensTheStudentDetailFromTheRow', async () => {
    mockListing();
    renderPage();

    await userEvent.click(await screen.findByText('Matemática I'));

    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent('/director/alumnos/31'));
  });

  it('saysNobodyIsAtRiskWhenTheListingIsEmptyWithoutFilters', async () => {
    mockListing({ items: [], count: attendanceRiskCount({ total: 0, free: 0, nearLimit: 0 }) });
    renderPage();

    expect(await screen.findByText('Ningún alumno en riesgo')).toBeInTheDocument();
  });

  it('offersToClearFiltersWhenTheFilteredListingIsEmpty', async () => {
    mockListing({ items: [] });
    renderPage('director', '/director/asistencia/en-riesgo?status=NEAR_LIMIT');

    expect(await screen.findByText('No hay alumnos con estos filtros')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Limpiar filtros' }));

    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent(/^\/director\/asistencia\/en-riesgo$/));
  });

  it('explainsForbiddenAccessWithALinkBackToHome', async () => {
    mockListing({ listStatus: 403 });
    renderPage();

    expect(await screen.findByText('No tenés permiso para ver este listado')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Ir a Inicio' })).toHaveAttribute('href', '/director/inicio');
  });

  it('retriesTheListingAfterAServerError', async () => {
    let failing = true;
    const requests = [];
    server.use(
      http.get(LIST_URL, ({ request }) => {
        requests.push(request.url);
        if (failing) return HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 });
        return HttpResponse.json(attendanceRiskPage([attendanceRiskItem()]));
      }),
      http.get(COUNT_URL, () => HttpResponse.json(attendanceRiskCount())),
    );
    renderPage();

    expect(await screen.findByText('No pudimos cargar el listado')).toBeInTheDocument();
    expect(screen.getByText('Revisá tu conexión y volvé a intentarlo.')).toBeInTheDocument();
    failing = false;
    await userEvent.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByRole('link', { name: 'Ver detalle de Gómez, Lucía, Matemática I' })).toBeInTheDocument();
    expect(requests.length).toBeGreaterThan(1);
  });

  it('keepsTheListingUsableWhenTheCountersFail', async () => {
    mockListing();
    server.use(http.get(COUNT_URL, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderPage();

    expect(await screen.findByRole('link', { name: 'Ver detalle de Gómez, Lucía, Matemática I' })).toBeInTheDocument();
    expect(screen.getByText('No pudimos cargar los contadores. Los números aparecen cuando se recupere la conexión.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /^Superaron el máximo/ })).toHaveTextContent('–');
  });

  it('showsTheCardLayoutWithTheClassCountOnCompactScreens', async () => {
    useCompactViewport();
    mockListing();
    renderPage();

    const name = await screen.findByRole('link', { name: 'Ver detalle de Gómez, Lucía, Matemática I' });
    const card = name.closest('.rounded-control');
    expect(card).not.toBeNull();
    expect(within(card).getByText('3 de 8 clases · 38 % · máx. 25 %')).toBeInTheDocument();
    expect(within(card).getByText('08/09/2025')).toBeInTheDocument();
    expect(within(card).getByText('Restantes')).toBeInTheDocument();
  });

  it('hasNoAccessibilityViolationsWithRows', async () => {
    mockListing();
    const { container } = renderPage();

    await screen.findByRole('link', { name: 'Ver detalle de Gómez, Lucía, Matemática I' });
    expect(await axe(container)).toHaveNoViolations();
  });
});
