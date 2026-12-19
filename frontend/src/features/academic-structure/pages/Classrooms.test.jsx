import { describe, expect, it } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { Classrooms } from './Classrooms';

const API = 'http://localhost:8080';

const CLASSROOMS = [
  { id: 1, name: 'Aula 1', capacity: 30, status: 'ACTIVE', activeSectionCount: 2, minimumCapacity: 28 },
  { id: 2, name: 'Aula 4', capacity: 25, status: 'ACTIVE', activeSectionCount: 0, minimumCapacity: null },
  { id: 3, name: 'Aula 10', capacity: 28, status: 'INACTIVE', activeSectionCount: 0, minimumCapacity: null },
];

function useClassroomHandlers(list = CLASSROOMS) {
  server.use(
    http.get(`${API}/classrooms`, () => HttpResponse.json(list)),
    http.get(`${API}/terms`, () => HttpResponse.json([{
        id: 9,
        description: '2.º cuatrimestre',
        year: 2026,
        type: 'SECOND_SEMESTER',
        status: 'ACTIVE',
        startDate: '2026-08-01T00:00:00',
        endDate: '2026-12-18T23:59:59',
        enrollmentStart: '2026-07-01T00:00:00',
        enrollmentEnd: '2026-07-31T23:59:59',
        enrollmentOpen: false,
      }])),
  );
}

function renderPage(role = 'preceptor') {
  return renderWithProviders(
    <Routes>
      <Route path={`/${role}/aulas`} element={<Classrooms />} />
    </Routes>,
    { route: `/${role}/aulas` },
  );
}

describe('Classrooms', () => {
  it('shows active classrooms by default with counters and the current term', async () => {
    useClassroomHandlers();
    renderPage();

    expect(await screen.findByText('Aula 1')).toBeInTheDocument();
    expect(screen.queryByText('Aula 10')).not.toBeInTheDocument();
    expect(screen.getByText(/Período vigente/)).toHaveTextContent('2.º cuatrimestre 2026');
    expect(screen.getByRole('button', { name: /Inactivas/ })).toHaveTextContent('1');
  });

  it('lists inactive classrooms when the inactive segment is chosen', async () => {
    useClassroomHandlers();
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Aula 1');

    await user.click(screen.getByRole('button', { name: /Inactivas/ }));

    expect(screen.getByText('Aula 10')).toBeInTheDocument();
    expect(screen.queryByText('Aula 4')).not.toBeInTheDocument();
  });

  it('creates a classroom from the sheet', async () => {
    useClassroomHandlers();
    let body;
    server.use(
      http.post(`${API}/classrooms`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ id: 50, ...body, status: 'ACTIVE', activeSectionCount: 0, minimumCapacity: null }, { status: 201 });
      }),
    );
    const user = userEvent.setup();
    renderPage('director');
    await screen.findByText('Aula 1');

    await user.click(screen.getByRole('button', { name: 'Nueva aula' }));
    await user.type(screen.getByLabelText('Nombre'), 'Aula 11');
    await user.type(screen.getByLabelText('Capacidad'), '40');
    await user.click(screen.getByRole('button', { name: 'Crear aula' }));

    await waitFor(() => expect(body).toEqual({ name: 'Aula 11', capacity: 40 }));
  });

  it('blocks lowering the capacity below the largest section', async () => {
    useClassroomHandlers();
    const user = userEvent.setup();
    renderPage();
    await user.click(await screen.findByText('Aula 1'));

    const capacity = screen.getByLabelText('Capacidad');
    await user.clear(capacity);
    await user.type(capacity, '20');

    expect(screen.getByText(/mínimo 28/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar cambios' })).toBeDisabled();
  });

  it('explains why a classroom in use cannot be deactivated', async () => {
    useClassroomHandlers();
    const user = userEvent.setup();
    renderPage();
    await user.click(await screen.findByText('Aula 1'));

    expect(screen.getByText(/2 comisiones la usan/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Desactivar aula' })).toBeDisabled();
  });

  it('asks for confirmation before deactivating an unused classroom', async () => {
    useClassroomHandlers();
    let deactivated = false;
    server.use(
      http.post(`${API}/classrooms/2/deactivate`, () => {
        deactivated = true;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderPage();
    await user.click(await screen.findByText('Aula 4'));

    await user.click(screen.getByRole('button', { name: 'Desactivar aula' }));
    expect(deactivated).toBe(false);
    await user.click(screen.getByRole('button', { name: 'Confirmar desactivación' }));

    await waitFor(() => expect(deactivated).toBe(true));
  });

  it('reactivates an inactive classroom', async () => {
    useClassroomHandlers();
    let reactivated = false;
    server.use(
      http.post(`${API}/classrooms/3/reactivate`, () => {
        reactivated = true;
        return HttpResponse.json({ ...CLASSROOMS[2], status: 'ACTIVE' });
      }),
    );
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Aula 1');
    await user.click(screen.getByRole('button', { name: /Inactivas/ }));
    await user.click(screen.getByText('Aula 10'));

    await user.click(screen.getByRole('button', { name: 'Reactivar aula' }));

    await waitFor(() => expect(reactivated).toBe(true));
  });

  it('points to the inactive homonym instead of creating a duplicate', async () => {
    useClassroomHandlers();
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Aula 1');

    await user.click(screen.getByRole('button', { name: 'Nueva aula' }));
    await user.type(screen.getByLabelText('Nombre'), 'aula 10');

    expect(screen.getByText(/Ya existe un aula inactiva «Aula 10»/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Abrir Aula 10' })).toBeInTheDocument();
  });

  it('shows the empty state when there are no classrooms', async () => {
    useClassroomHandlers([]);
    renderPage();

    expect(await screen.findByText('Todavía no hay aulas')).toBeInTheDocument();
  });
});
