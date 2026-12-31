import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes, useLocation } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { Contactos } from '@/features/crm/pages/Contactos';
import { writeTabRole } from '@/lib/activeRole';

beforeEach(() => writeTabRole('PRECEPTOR'));

vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));

const API = 'http://localhost:8080';

function Where() {
  const location = useLocation();
  return <div>{location.search}</div>;
}

const callContact = {
  id: 1,
  studentId: 11,
  prospectName: 'Gómez, Ana',
  type: 'CALL',
  note: 'Pidió el programa de la carrera',
  authorPersonId: 7,
  authorName: 'Paz, Lucía',
  createdAt: '2026-12-10T10:00:00Z',
};

const systemContact = {
  id: 2,
  studentId: 12,
  prospectName: 'Ruiz, Valentina',
  type: 'NOTE',
  note: 'La solicitud de ingreso fue rechazada',
  authorPersonId: null,
  authorName: null,
  createdAt: '2026-12-09T10:00:00Z',
};

const facets = {
  total: 2,
  type: [
    { value: 'CALL', count: 1 },
    { value: 'MESSAGE', count: 0 },
    { value: 'VISIT', count: 0 },
    { value: 'NOTE', count: 1 },
  ],
  author: [
    { personId: null, label: null, count: 1 },
    { personId: 7, label: 'Paz, Lucía', count: 1 },
  ],
  authorTruncated: false,
};

function respondWith(items, seen = [], seenFacets = []) {
  server.use(
    http.get(`${API}/prospect-contacts`, ({ request }) => {
      seen.push(new URL(request.url).searchParams);
      return HttpResponse.json({ items, page: 0, size: 20, totalElements: items.length });
    }),
    http.get(`${API}/prospect-contacts/facets`, ({ request }) => {
      seenFacets.push(new URL(request.url).searchParams);
      return HttpResponse.json(facets);
    }),
  );
}

function renderPage(route = '/crm/contactos') {
  return renderWithProviders(<Contactos />, { route });
}

describe('Contactos', () => {
  it('lists the contacts and shows system notes as Sistema', async () => {
    respondWith([callContact, systemContact]);
    renderPage();

    expect(await screen.findByText('Pidió el programa de la carrera')).toBeInTheDocument();
    expect(screen.getByText('Paz, Lucía')).toBeInTheDocument();
    expect(screen.getByText('Sistema')).toBeInTheDocument();
    expect(screen.getByText('Llamada')).toBeInTheDocument();
    expect(screen.getByText('Lo último que se habló con cada interesado')).toBeInTheDocument();
  });

  it('sends the sort and the search chosen by the user', async () => {
    const seen = [];
    respondWith([callContact], seen);
    renderPage();
    await screen.findByText('Pidió el programa de la carrera');

    await userEvent.click(screen.getByRole('button', { name: /^Fecha/ }));
    await waitFor(() => expect(seen.at(-1).get('sort')).toBe('createdAt,asc'));

    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar contactos' }), 'programa');
    await waitFor(() => expect(seen.at(-1).get('search')).toBe('programa'));
  });

  it('maps the url filters to the list and facets params', async () => {
    const seen = [];
    const seenFacets = [];
    respondWith([callContact], seen, seenFacets);
    renderPage('/crm/contactos?f_type=CALL,VISIT&f_author=7,none&f_note=programa&f_createdAt_from=2026-12-01&f_createdAt_to=2026-12-31');

    await screen.findByText('Pidió el programa de la carrera');

    await waitFor(() => {
      const params = seen.at(-1);
      expect(params.getAll('types')).toEqual(['CALL', 'VISIT']);
      expect(params.getAll('authorPersonIds')).toEqual(['7']);
      expect(params.get('systemAuthored')).toBe('true');
      expect(params.get('note')).toBe('programa');
      expect(params.get('createdFrom')).toBe('2026-12-01');
      expect(params.get('createdTo')).toBe('2026-12-31');
      expect(params.get('page')).toBe('0');
      expect(params.get('sort')).toBeNull();
    });
    await waitFor(() => expect(seenFacets.at(-1).getAll('types')).toEqual(['CALL', 'VISIT']));
    expect(await screen.findByText('4 filtros activos')).toBeInTheDocument();
  });

  it('shows the empty state when there are no contacts', async () => {
    respondWith([]);
    renderPage();

    expect(await screen.findByText('Todavía no hay contactos')).toBeInTheDocument();
  });

  it('offers to clear the filters when nothing matches', async () => {
    const seen = [];
    respondWith([], seen);
    renderPage('/crm/contactos?f_type=VISIT');

    expect(await screen.findByText('Ningún contacto coincide')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Limpiar todos los filtros' }));

    await waitFor(() => expect(seen.at(-1).getAll('types')).toEqual([]));
  });

  it('offers to clear the search when it matches nothing', async () => {
    respondWith([]);
    renderPage('/crm/contactos?q=zzz');

    expect(await screen.findByText('Ningún contacto coincide')).toBeInTheDocument();
  });

  it('opens the prospect when clicking the row', async () => {
    respondWith([callContact]);
    renderWithProviders(
      <Routes>
        <Route path="/crm/contactos" element={<Contactos />} />
        <Route path="/crm/interesados" element={<Where />} />
      </Routes>,
      { route: '/crm/contactos' },
    );

    await userEvent.click((await screen.findByText('Pidió el programa de la carrera')).closest('tr'));

    expect(await screen.findByText(/open=11/)).toBeInTheDocument();
  });

  it('offers a filter on every column and no per-row button', async () => {
    respondWith([callContact]);
    renderPage();

    await screen.findByText('Pidió el programa de la carrera');

    ['interesado', 'tipo', 'nota', 'quién atendió', 'fecha'].forEach((title) => {
      expect(screen.getByRole('button', { name: `Filtrar por ${title}` })).toBeInTheDocument();
    });
    expect(screen.queryByRole('button', { name: /^Abrir/ })).not.toBeInTheDocument();
  });

  it('keeps the search outside the table box and the table as the only box', async () => {
    respondWith([callContact]);
    renderPage();

    const search = await screen.findByRole('searchbox', { name: 'Buscar contactos' });
    const table = await screen.findByRole('table', { name: 'Contactos' });

    expect(table.contains(search)).toBe(false);
    expect(search.closest('[data-slot="card"]')).toBeNull();
    expect(table.closest('[data-slot="card"]')).toBeNull();
  });

  it('shows the error state with a retry button', async () => {
    server.use(
      http.get(`${API}/prospect-contacts`, () => new HttpResponse(null, { status: 500 })),
      http.get(`${API}/prospect-contacts/facets`, () => new HttpResponse(null, { status: 500 })),
    );
    renderPage();

    expect(await screen.findByRole('button', { name: /Reintentar/ })).toBeInTheDocument();
  });

  it('shows the no-access state on 403', async () => {
    server.use(
      http.get(`${API}/prospect-contacts`, () => new HttpResponse(null, { status: 403 })),
      http.get(`${API}/prospect-contacts/facets`, () => new HttpResponse(null, { status: 403 })),
    );
    renderPage();

    expect(await screen.findByText('No tenés acceso al CRM')).toBeInTheDocument();
  });
});
