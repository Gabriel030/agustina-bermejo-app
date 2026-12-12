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

function respondWith(buckets) {
  server.use(
    http.get(`${API}/prospect-tasks/mine`, ({ request }) => {
      const items = buckets[new URL(request.url).searchParams.get('filter')] ?? [];
      return HttpResponse.json({ items, page: 0, size: 20, totalElements: items.length });
    }),
  );
}

function renderPage() {
  return renderWithProviders(<MisTareas />, { route: '/preceptor/crm/mis-tareas' });
}

describe('MisTareas', () => {
  it('starts on overdue tasks and shows a counter on every chip', async () => {
    givePermissions();
    respondWith({ OVERDUE: [task], TODAY: [{ ...task, id: 6 }, { ...task, id: 7 }], UPCOMING: [] });
    renderPage();

    expect(await screen.findByText('Llamar para confirmar la reunión')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Vencidas/ })).toHaveAttribute('aria-pressed', 'true');
    await waitFor(() => expect(screen.getByRole('button', { name: /Hoy/ })).toHaveTextContent('2'));
    expect(screen.getByText(/^Vencida · /)).toBeInTheDocument();
    expect(screen.getByText('Solo las que te asignaron a vos')).toBeInTheDocument();
  });

  it('requests the chosen bucket when switching chips', async () => {
    givePermissions();
    const seen = [];
    server.use(
      http.get(`${API}/prospect-tasks/mine`, ({ request }) => {
        seen.push(new URL(request.url).searchParams.get('filter'));
        return HttpResponse.json({ items: [], page: 0, size: 20, totalElements: 0 });
      }),
    );
    renderPage();

    await userEvent.click(await screen.findByRole('button', { name: /Próximas/ }));

    expect(await screen.findByText('No tenés tareas próximas')).toBeInTheDocument();
    expect(screen.getByText('Las tareas nuevas aparecen acá apenas se asignan.')).toBeInTheDocument();
    expect(seen).toContain('UPCOMING');
  });

  it('marks a task as done from its checkbox', async () => {
    givePermissions();
    let completed = null;
    respondWith({ OVERDUE: [task] });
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
    respondWith({ OVERDUE: [task] });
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
    respondWith({ OVERDUE: [task] });
    renderPage();

    expect(await screen.findByRole('checkbox', { name: /Marcar como hecha/ })).toBeDisabled();
  });

  it('shows the no-access state on 403', async () => {
    givePermissions();
    server.use(http.get(`${API}/prospect-tasks/mine`, () => new HttpResponse(null, { status: 403 })));
    renderPage();

    expect(await screen.findByText('No tenés acceso al CRM')).toBeInTheDocument();
  });
});
