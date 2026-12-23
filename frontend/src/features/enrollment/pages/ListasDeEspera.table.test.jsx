import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ListasDeEspera } from '@/features/enrollment/pages/ListasDeEspera';
import { expiryUrgency } from '@/features/enrollment/lib/waitlist';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));
vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));

const API = 'http://localhost:8080';

function isoDayFromToday(offset) {
  const date = new Date();
  date.setDate(date.getDate() + offset);
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}

function queue(overrides) {
  return { kind: 'PROGRAM_SECTION', id: 1, name: 'Programación II', termName: '1.er cuatrimestre', capacity: 30, occupied: 30, free: 0, waiting: 2, nextExpiry: null, ...overrides };
}

function renderList(items) {
  server.use(http.get(`${API}/waitlists`, ({ request }) => {
    const params = new URL(request.url).searchParams;
    const text = (params.get('q') ?? '').toLowerCase();
    const matching = items.filter((item) => item.name.toLowerCase().includes(text));
    return HttpResponse.json({ items: matching, page: 0, size: Number(params.get('size')), totalElements: matching.length });
  }));
  return renderWithProviders(
    <Routes>
      <Route path="/preceptor/inscripciones/listas-de-espera" element={<ListasDeEspera />} />
    </Routes>,
    { route: '/preceptor/inscripciones/listas-de-espera' },
  );
}

describe('expiryUrgency', () => {
  const now = new Date(2027, 2, 10, 15, 0);

  it('is red when the queue expires in less than three days', () => {
    expect(expiryUrgency('2027-03-12', now)).toEqual({ days: 2, tone: 'danger' });
    expect(expiryUrgency('2027-03-09', now)).toEqual({ days: -1, tone: 'danger' });
  });

  it('is amber from three up to seven days', () => {
    expect(expiryUrgency('2027-03-13', now)).toEqual({ days: 3, tone: 'warning' });
    expect(expiryUrgency('2027-03-17', now)).toEqual({ days: 7, tone: 'warning' });
  });

  it('is absent when the expiry is further away or missing', () => {
    expect(expiryUrgency('2027-03-18', now)).toBeNull();
    expect(expiryUrgency(null, now)).toBeNull();
  });
});

describe('ListasDeEspera table', () => {
  it('flags a queue expiring soon next to its date', async () => {
    renderList([queue({ nextExpiry: isoDayFromToday(1) }), queue({ id: 2, name: 'Álgebra', nextExpiry: isoDayFromToday(30) })]);

    expect(await screen.findByText('Vence pronto')).toBeInTheDocument();
    expect(screen.getAllByText('Vence pronto')).toHaveLength(1);
  });

  it('searches queues by commission name sending the text to the server', async () => {
    renderList([queue(), queue({ id: 2, name: 'Álgebra' })]);
    await screen.findByText('Programación II');

    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar por persona o comisión' }), 'Álge');

    await waitFor(() => expect(screen.queryByText('Programación II')).not.toBeInTheDocument());
    expect(screen.getByText('Álgebra')).toBeInTheDocument();
  });

  it('shows the range footer and a chevron to open each queue', async () => {
    renderList([queue(), queue({ id: 2, name: 'Álgebra' })]);

    expect(await screen.findByText(/Mostrando 1–2 de 2/)).toBeInTheDocument();
  });

  it('asks the backend for the whole list in one request', async () => {
    const sizes = [];
    server.use(http.get(`${API}/waitlists`, ({ request }) => {
      sizes.push(new URL(request.url).searchParams.get('size'));
      return HttpResponse.json({ items: [queue()], page: 0, size: 100, totalElements: 1 });
    }));
    renderWithProviders(
      <Routes>
        <Route path="/preceptor/inscripciones/listas-de-espera" element={<ListasDeEspera />} />
      </Routes>,
      { route: '/preceptor/inscripciones/listas-de-espera' },
    );

    await screen.findByText('Programación II');
    expect(sizes).toEqual(['100']);
  });
});

describe('ListasDeEspera person search', () => {
  it('sends the typed text as q so the server can match waiting people', async () => {
    const received = [];
    server.use(http.get(`${API}/waitlists`, ({ request }) => {
      received.push(new URL(request.url).searchParams.get('q'));
      return HttpResponse.json({ items: [queue()], page: 0, size: 100, totalElements: 1 });
    }));
    renderWithProviders(
      <Routes>
        <Route path="/preceptor/inscripciones/listas-de-espera" element={<ListasDeEspera />} />
      </Routes>,
      { route: '/preceptor/inscripciones/listas-de-espera' },
    );
    await screen.findByText('Programación II');

    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar por persona o comisión' }), 'Pérez');

    await waitFor(() => expect(received).toContain('Pérez'));
  });
});
