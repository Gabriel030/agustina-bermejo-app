import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes, useLocation } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { MisTareas } from '@/features/crm/pages/MisTareas';

vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));

const API = 'http://localhost:8080';

function Where() {
  const location = useLocation();
  return <div>{location.search}</div>;
}

const task = {
  id: 5,
  studentId: 11,
  prospectName: 'Gómez, Ana',
  description: 'Llamar para confirmar la reunión',
  dueDate: '2026-12-10',
  status: 'OPEN',
  overdue: true,
  assignedPersonId: 7,
  assignedPersonName: 'Paz, Lucía',
  completedAt: null,
  createdAt: '2026-12-01T10:00:00Z',
};

function givePermissions(manage = true) {
  server.use(
    http.get(`${API}/me/permissions`, () =>
      HttpResponse.json({ permissionCodes: manage ? ['enrollment.read_prospects', 'enrollment.manage_prospects'] : ['enrollment.read_prospects'] }),
    ),
  );
}

const facets = {
  total: 3,
  due: [
    { value: 'OVERDUE', count: 1 },
    { value: 'TODAY', count: 2 },
    { value: 'UPCOMING', count: 0 },
  ],
};

function respondWith(items, seen = []) {
  server.use(
    http.get(`${API}/prospect-tasks/mine`, ({ request }) => {
      seen.push(new URL(request.url).searchParams);
      return HttpResponse.json({ items, page: 0, size: 20, totalElements: items.length });
    }),
    http.get(`${API}/prospect-tasks/mine/facets`, () => HttpResponse.json(facets)),
  );
}

function renderPage(route = '/preceptor/crm/mis-tareas') {
  return renderWithProviders(<MisTareas />, { route });
}

describe('MisTareas', () => {
  it('starts filtered on overdue tasks and shows the active filter', async () => {
    givePermissions();
    const seen = [];
    respondWith([task], seen);
    renderPage();

    expect(await screen.findByText('Llamar para confirmar la reunión')).toBeInTheDocument();
    expect(seen.at(-1).getAll('due')).toEqual(['OVERDUE']);
    expect(await screen.findByText('1 filtro activo')).toBeInTheDocument();
    expect(screen.getByText(/^Vencida · /)).toBeInTheDocument();
    expect(screen.getByText('Solo las que te asignaron a vos')).toBeInTheDocument();
  });

  it('asks for every task once the default filter is cleared', async () => {
    givePermissions();
    const seen = [];
    respondWith([task], seen);
    renderPage();
    await screen.findByText('Llamar para confirmar la reunión');

    await userEvent.click(screen.getByRole('button', { name: 'Limpiar todos' }));

    await waitFor(() => expect(seen.at(-1).getAll('due')).toEqual([]));
  });

  it('sends the sort and the text filters chosen in the headers', async () => {
    givePermissions();
    const seen = [];
    respondWith([task], seen);
    renderPage();
    await screen.findByText('Llamar para confirmar la reunión');

    await userEvent.click(screen.getByRole('button', { name: /^Vence/ }));
    await waitFor(() => expect(seen.at(-1).get('sort')).toBe('dueDate,asc'));

    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar tareas' }), 'reunión');
    await waitFor(() => expect(seen.at(-1).get('search')).toBe('reunión'));
  });

  it('shows the empty state when nobody has tasks', async () => {
    givePermissions();
    respondWith([]);
    renderPage('/preceptor/crm/mis-tareas?f_dueDate=');

    expect(await screen.findByText('No tenés tareas')).toBeInTheDocument();
    expect(screen.getByText('Las tareas nuevas aparecen acá apenas se asignan.')).toBeInTheDocument();
  });

  it('marks a task as done from its checkbox', async () => {
    givePermissions();
    let completed = null;
    respondWith([task]);
    server.use(
      http.post(`${API}/prospect-tasks/5/completion`, () => {
        completed = 5;
        return HttpResponse.json({ ...task, status: 'DONE', overdue: false });
      }),
    );
    renderPage();

    await userEvent.click(await screen.findByRole('checkbox', { name: 'Marcar como hecha: Llamar para confirmar la reunión' }));

    await waitFor(() => expect(completed).toBe(5));
  });

  it('opens the prospect detail from the Abrir button', async () => {
    givePermissions();
    respondWith([task]);
    renderWithProviders(
      <Routes>
        <Route path="/preceptor/crm/mis-tareas" element={<MisTareas />} />
        <Route path="/preceptor/crm/interesados" element={<Where />} />
      </Routes>,
      { route: '/preceptor/crm/mis-tareas' },
    );

    await userEvent.click(await screen.findByRole('button', { name: 'Abrir' }));

    expect(await screen.findByText(/open=11/)).toBeInTheDocument();
  });

  it('does not let users without manage permission complete tasks', async () => {
    givePermissions(false);
    respondWith([task]);
    renderPage();

    expect(await screen.findByRole('checkbox', { name: /Marcar como hecha/ })).toBeDisabled();
  });

  it('shows the no-access state on 403', async () => {
    givePermissions();
    server.use(
      http.get(`${API}/prospect-tasks/mine`, () => new HttpResponse(null, { status: 403 })),
      http.get(`${API}/prospect-tasks/mine/facets`, () => new HttpResponse(null, { status: 403 })),
    );
    renderPage();

    expect(await screen.findByText('No tenés acceso al CRM')).toBeInTheDocument();
  });
});
