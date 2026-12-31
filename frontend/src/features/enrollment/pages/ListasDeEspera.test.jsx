import { beforeEach, describe, expect, it, vi } from 'vitest';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes, useLocation } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { errorBody } from '@/test/fixtures/errors';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ListasDeEspera } from '@/features/enrollment/pages/ListasDeEspera';
import { writeTabRole } from '@/lib/activeRole';

beforeEach(() => writeTabRole('PRECEPTOR'));

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));
vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));

const API = 'http://localhost:8080';

const queues = [
  { kind: 'PROGRAM_SECTION', id: 1, name: 'Programación II, Comisión A', termName: '1.er cuatrimestre 2027', capacity: 30, occupied: 30, free: 0, waiting: 7, nextExpiry: null },
  { kind: 'COURSE', id: 3, name: 'Cosmetología Facial', termName: 'Cohorte marzo 2027', capacity: 25, occupied: 24, free: 1, waiting: 3, nextExpiry: '2027-03-20' },
];

function LocationProbe() {
  return <output data-testid="location">{useLocation().search}</output>;
}

function renderList(route = '/inscripciones/listas-de-espera') {
  return renderWithProviders(
    <>
      <Routes>
        <Route path="/inscripciones/listas-de-espera" element={<ListasDeEspera />} />
        <Route path="/inscripciones/listas-de-espera/:kind/:id" element={<div>Detalle de la lista</div>} />
      </Routes>
      <LocationProbe />
    </>,
    { route },
  );
}

describe('ListasDeEspera', () => {
  it('keepsOnlyTheQueuesOfTheProgramInTheUrl', async () => {
    server.use(
      http.get(`${API}/waitlists`, () => HttpResponse.json({ items: queues, page: 0, size: 20, totalElements: 2 })),
      http.get(`${API}/waitlists/programs/5`, () => HttpResponse.json({ waiting: 2, sectionIds: [1] })),
    );

    renderList('/inscripciones/listas-de-espera?programId=5');

    expect(await screen.findByText('Programación II, Comisión A')).toBeInTheDocument();
    expect(screen.queryByText('Cosmetología Facial')).not.toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Ver todas' }));
    expect(await screen.findByText('Cosmetología Facial')).toBeInTheDocument();
  });

  it('readsTheSearchAndColumnFiltersFromTheUrlAndClearsThem', async () => {
    server.use(http.get(`${API}/waitlists`, () => HttpResponse.json({ items: queues, page: 0, size: 20, totalElements: 2 })));

    renderList('/inscripciones/listas-de-espera?q=cos&capacity=Con+lugar+libre');

    expect(await screen.findByText('Cosmetología Facial')).toBeInTheDocument();
    expect(screen.queryByText('Programación II, Comisión A')).not.toBeInTheDocument();
    expect(screen.getByRole('searchbox')).toHaveValue('cos');
    await userEvent.click(screen.getByRole('button', { name: /Limpiar todos/ }));

    expect(await screen.findByText('Programación II, Comisión A')).toBeInTheDocument();
    expect(screen.getByTestId('location')).toBeEmptyDOMElement();
  });

  it('writesTheSearchAndColumnFiltersToTheUrl', async () => {
    server.use(http.get(`${API}/waitlists`, () => HttpResponse.json({ items: queues, page: 0, size: 20, totalElements: 2 })));
    renderList();
    await screen.findByText('Cosmetología Facial');

    await userEvent.type(screen.getByRole('searchbox'), 'facial');
    await userEvent.click(screen.getByRole('button', { name: /Filtrar por Tipo/ }));
    await userEvent.click((await screen.findAllByRole('checkbox'))[1]);

    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent(/q=facial/));
    expect(screen.getByTestId('location')).toHaveTextContent(/kind=/);
  });

  it('leaves the breadcrumb to the role shell', () => {
    renderList();

    expect(screen.getByRole('heading', { level: 1, name: 'Listas de espera' })).toBeInTheDocument();
    expect(screen.queryByRole('navigation', { name: 'Ruta de navegación' })).not.toBeInTheDocument();
  });

  it('shows each queue as a card with the name as title on a phone', async () => {
    vi.mocked(useMediaQuery).mockReturnValue(true);
    server.use(http.get(`${API}/waitlists`, () => HttpResponse.json({ items: queues, page: 0, size: 20, totalElements: 2 })));

    renderList();

    expect(await screen.findByText('Programación II, Comisión A')).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
    expect(screen.getAllByText('Cupo')).toHaveLength(2);
    vi.mocked(useMediaQuery).mockReturnValue(false);
  });

  it('shows every queue with its seats and waiting count', async () => {
    server.use(http.get(`${API}/waitlists`, () => HttpResponse.json({ items: queues, page: 0, size: 20, totalElements: 2 })));

    renderList();

    expect(await screen.findByText('Programación II, Comisión A')).toBeInTheDocument();
    expect(screen.getByText('Cosmetología Facial')).toBeInTheDocument();
    expect(screen.getByText('1 lugar libre')).toBeInTheDocument();
    expect(screen.getByText('30 / 30')).toBeInTheDocument();
  });

  it('opens the queue detail when a row is clicked', async () => {
    server.use(http.get(`${API}/waitlists`, () => HttpResponse.json({ items: queues, page: 0, size: 20, totalElements: 2 })));
    renderList();

    await userEvent.click(await screen.findByText('Cosmetología Facial'));

    expect(await screen.findByText('Detalle de la lista')).toBeInTheDocument();
  });

  it('starts filtered by free seats when the link carries the parameter', async () => {
    server.use(http.get(`${API}/waitlists`, () => HttpResponse.json({ items: queues, page: 0, size: 100, totalElements: 2 })));

    renderList('/inscripciones/listas-de-espera?withFreeSeat=true');

    expect(await screen.findByText('Cosmetología Facial')).toBeInTheDocument();
    expect(screen.queryByText('Programación II, Comisión A')).not.toBeInTheDocument();
    expect(screen.getByText(/Mostrando 1–1 de 1/)).toBeInTheDocument();
  });

  it('has no loose type, expiry or free seat controls above the table', async () => {
    server.use(http.get(`${API}/waitlists`, () => HttpResponse.json({ items: queues, page: 0, size: 100, totalElements: 2 })));
    renderList();
    await screen.findByText('Cosmetología Facial');

    expect(screen.queryByRole('combobox')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Vence en 7 días/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Con cupo libre/ })).not.toBeInTheDocument();
  });

  it('filters by the seats column and clears the filters from the empty state', async () => {
    server.use(http.get(`${API}/waitlists`, ({ request }) => {
      const found = new URL(request.url).searchParams.get('q') ? [] : queues;
      return HttpResponse.json({ items: found, page: 0, size: 100, totalElements: found.length });
    }));
    renderList();
    await screen.findByText('Cosmetología Facial');

    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar por persona o comisión' }), 'zzz');

    expect(await screen.findByText('Ninguna lista coincide')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Limpiar filtros' }));
    expect(await screen.findByText('Cosmetología Facial')).toBeInTheDocument();
  });

  it('shows the empty state when nobody is waiting', async () => {
    renderList();

    expect(await screen.findByText('Nadie está esperando')).toBeInTheDocument();
  });

  it('offers a retry when the lists fail to load', async () => {
    server.use(http.get(`${API}/waitlists`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));

    renderList();

    expect(await screen.findByText('No pudimos cargar las listas de espera')).toBeInTheDocument();
  });
});
