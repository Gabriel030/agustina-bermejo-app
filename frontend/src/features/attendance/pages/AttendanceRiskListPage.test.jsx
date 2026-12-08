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
import { termFixture } from '@/test/fixtures/terms';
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
    http.get(`${API}/programs`, () => HttpResponse.json([{ id: 7, name: 'Tecnicatura en Programación' }])),
    http.get(`${API}/terms`, () => HttpResponse.json([termFixture({ id: 5, description: '1.er cuatrimestre 2026' })])),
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

    const link = await screen.findByRole('link', { name: 'Ver detalle de Lucía Gómez, Matemática I' });
    expect(link).toHaveAttribute('href', `/${role}/alumnos/31`);
  });

  it('showsPercentagesWithoutDecimalsAndTheClassCountAsText', async () => {
    mockListing();
    renderPage();

    const row = (await screen.findByRole('link', { name: /Ver detalle de Lucía Gómez/ })).closest('tr');
    expect(within(row).getByText('38 %')).toBeInTheDocument();
    expect(within(row).getByText('3 de 8 clases · máx. 25 %')).toBeInTheDocument();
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

    await waitFor(() => expect(requests.at(-1)).toMatchObject({ status: 'FREE', page: '0', size: '20' }));
    expect(screen.getByTestId('location')).toHaveTextContent('?status=FREE');
    expect(screen.getByRole('button', { name: /^Superaron el máximo/ })).toHaveAttribute('aria-pressed', 'true');

    await userEvent.click(screen.getByRole('button', { name: /^Superaron el máximo/ }));
    await waitFor(() => expect(requests.at(-1)).not.toHaveProperty('status'));
    expect(screen.getByTestId('location')).not.toHaveTextContent('status=');
  });

  it('paginatesOnTheServerWithThePageInTheUrl', async () => {
    const requests = mockListing({ totalElements: 45 });
    renderPage();

    await userEvent.click(await screen.findByRole('button', { name: 'Siguiente →' }));

    await waitFor(() => expect(requests.at(-1)).toMatchObject({ page: '1', size: '20' }));
    expect(screen.getByTestId('location')).toHaveTextContent('?page=2');
    expect(screen.getByText('Página 2 de 3')).toBeInTheDocument();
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
      http.get(`${API}/programs`, () => HttpResponse.json([])),
      http.get(`${API}/terms`, () => HttpResponse.json([])),
    );
    renderPage();

    expect(await screen.findByText('No pudimos cargar el listado')).toBeInTheDocument();
    expect(screen.getByText('Revisá tu conexión y volvé a intentarlo.')).toBeInTheDocument();
    failing = false;
    await userEvent.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByRole('link', { name: 'Ver detalle de Lucía Gómez, Matemática I' })).toBeInTheDocument();
    expect(requests.length).toBeGreaterThan(1);
  });

  it('keepsTheListingUsableWhenTheCountersFail', async () => {
    mockListing();
    server.use(http.get(COUNT_URL, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderPage();

    expect(await screen.findByRole('link', { name: 'Ver detalle de Lucía Gómez, Matemática I' })).toBeInTheDocument();
    expect(screen.getByText('No pudimos cargar los contadores. Los números aparecen cuando se recupere la conexión.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /^Superaron el máximo/ })).toHaveTextContent('–');
  });

  it('showsTheCardLayoutWithTheClassCountOnCompactScreens', async () => {
    useCompactViewport();
    mockListing();
    renderPage();

    const name = await screen.findByRole('link', { name: 'Ver detalle de Lucía Gómez, Matemática I' });
    const card = name.closest('.rounded-control');
    expect(card).not.toBeNull();
    expect(within(card).getByText('3 de 8 clases · máx. 25 %')).toBeInTheDocument();
    expect(within(card).getByText('08/09/2025')).toBeInTheDocument();
    expect(within(card).queryByText('Inasistencias')).not.toBeInTheDocument();
    expect(within(card).queryByText('Restantes')).not.toBeInTheDocument();
  });

  it('disablesTheSelectorsAndOffersRetryWhenTheCatalogsFail', async () => {
    mockListing();
    server.use(http.get(`${API}/programs`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderPage();

    expect(await screen.findByText('No pudimos cargar las carreras. Podés filtrar por período y estado.')).toBeInTheDocument();
    expect(screen.getByRole('combobox', { name: 'Carrera' })).toBeDisabled();
    expect(screen.getByRole('combobox', { name: 'Carrera' })).toHaveDisplayValue('No disponible');
    expect(screen.getByRole('combobox', { name: 'Período' })).toBeEnabled();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('hasNoAccessibilityViolationsWithRows', async () => {
    mockListing();
    const { container } = renderPage();

    await screen.findByRole('link', { name: 'Ver detalle de Lucía Gómez, Matemática I' });
    expect(await axe(container)).toHaveNoViolations();
  });
});
