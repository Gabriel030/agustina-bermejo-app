import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { MisTareas } from '@/features/crm/pages/MisTareas';

vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));

const API = 'http://localhost:8080';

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

describe('MisTareas', () => {
  it('requests the chosen bucket and paginates', async () => {
    givePermissions();
    const seen = [];
    server.use(
      http.get(`${API}/prospect-tasks/mine`, ({ request }) => {
        seen.push(new URL(request.url).searchParams);
        return HttpResponse.json({ items: [task], page: 0, size: 20, totalElements: 41 });
      }),
    );
    renderWithProviders(<MisTareas />, { route: '/preceptor/crm/mis-tareas' });

    expect(await screen.findByText('Llamar para confirmar la reunión')).toBeInTheDocument();
    expect(seen[0].get('filter')).toBe('TODAY');
    expect(screen.getByText('Vencida')).toBeInTheDocument();

    await userEvent.click(screen.getByRole('button', { name: 'Vencidas' }));
    await waitFor(() => expect(seen.at(-1).get('filter')).toBe('OVERDUE'));
    expect(screen.getByText('Gómez, Ana').closest('a')).toHaveAttribute('href', expect.stringContaining('interesados?search='));
  });

  it('marks a task as done', async () => {
    givePermissions();
    let completed = null;
    server.use(
      http.get(`${API}/prospect-tasks/mine`, () => HttpResponse.json({ items: [task], page: 0, size: 20, totalElements: 1 })),
      http.post(`${API}/prospect-tasks/5/completion`, () => {
        completed = 5;
        return HttpResponse.json({ ...task, status: 'DONE', overdue: false });
      }),
    );
    renderWithProviders(<MisTareas />, { route: '/preceptor/crm/mis-tareas' });

    await userEvent.click(await screen.findByRole('button', { name: 'Marcar como hecha' }));

    await waitFor(() => expect(completed).toBe(5));
  });

  it('shows the empty state of the bucket', async () => {
    givePermissions();
    server.use(http.get(`${API}/prospect-tasks/mine`, () => HttpResponse.json({ items: [], page: 0, size: 20, totalElements: 0 })));
    renderWithProviders(<MisTareas />, { route: '/preceptor/crm/mis-tareas' });

    expect(await screen.findByText('No tenés tareas para hoy.')).toBeInTheDocument();
  });

  it('does not offer to complete tasks without manage permission', async () => {
    givePermissions(false);
    server.use(http.get(`${API}/prospect-tasks/mine`, () => HttpResponse.json({ items: [task], page: 0, size: 20, totalElements: 1 })));
    renderWithProviders(<MisTareas />, { route: '/preceptor/crm/mis-tareas' });

    expect(await screen.findByText('Llamar para confirmar la reunión')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Marcar como hecha' })).not.toBeInTheDocument();
  });

  it('shows the no-access state on 403', async () => {
    givePermissions();
    server.use(http.get(`${API}/prospect-tasks/mine`, () => new HttpResponse(null, { status: 403 })));
    renderWithProviders(<MisTareas />, { route: '/preceptor/crm/mis-tareas' });

    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
  });
});
