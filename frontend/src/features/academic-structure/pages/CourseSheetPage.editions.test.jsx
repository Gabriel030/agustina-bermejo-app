import { describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route, useLocation } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { CourseSheetPage } from './CourseSheetPage';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));
vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: { roles: ['DIRECTOR'] } }) }));

const API = 'http://localhost:8080';

function anEdition(id, extra = {}) {
  return {
    id,
    status: 'APPROVED',
    termId: 7,
    termName: 'Ciclo lectivo',
    courseId: 10,
    createdByName: 'Preceptor Demo',
    sectionCodes: [`PA-${id}`],
    preceptorNames: [],
    teachingMode: 'IN_PERSON',
    startDate: '2099-03-01',
    endDate: '2099-07-01',
    registrationStart: null,
    registrationEnd: null,
    ...extra,
  };
}

function mockCourse(editions) {
  server.use(
    http.get(`${API}/courses/10`, () => HttpResponse.json({ id: 10, name: 'Primeros auxilios', durationMonths: 4 })),
    http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json(editions)),
    http.get(`${API}/academic-offering-cycles/:id/sections`, () => HttpResponse.json([])),
    http.get(`${API}/academic-offering-cycles/:id/occupancy`, ({ params }) =>
      HttpResponse.json({ cycleId: Number(params.id), sections: [{ sectionId: 1, kind: 'COURSE', name: 'Comisión A', enrolled: 17, waitlisted: 0 }] }),
    ),
  );
}

function CurrentPath() {
  const location = useLocation();
  return <output data-testid="path">{`${location.pathname}${location.search}`}</output>;
}

function renderSheet(role) {
  return renderWithProviders(
    <>
      <Routes>
        <Route path="/:role/oferta-academica/cursos/:cursoId" element={<CourseSheetPage />} />
        <Route path="*" element={null} />
      </Routes>
      <CurrentPath />
    </>,
    { route: `/${role}/oferta-academica/cursos/10` },
  );
}

const EDITIONS = [
  anEdition(1, { startDate: '2000-03-01', endDate: '2000-07-01' }),
  anEdition(2, { status: 'PENDING_APPROVAL', preceptorNames: ['Ana Prueba'] }),
  anEdition(3, { teachingMode: 'ONLINE' }),
];

describe('CourseSheetPage editions table', () => {
  it('lists the current editions with mode, enrolled count, phase and preceptor, hiding finished ones', async () => {
    mockCourse(EDITIONS);
    renderSheet('director');

    const pending = (await screen.findByRole('link', { name: 'PA-2' })).closest('tr');
    expect(within(pending).getByText('Pendiente de autorización')).toBeInTheDocument();
    expect(within(pending).getByText('Ana Prueba')).toBeInTheDocument();
    expect(await within(pending).findByText('17')).toBeInTheDocument();
    const online = screen.getByRole('link', { name: 'PA-3' }).closest('tr');
    expect(within(online).getByText('Virtual')).toBeInTheDocument();
    expect(within(online).getByText('Inscripción abierta')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'PA-1' })).not.toBeInTheDocument();
  });

  it('shows ten editions per page', async () => {
    mockCourse(Array.from({ length: 11 }, (_, index) => anEdition(index + 2, { startDate: `2099-03-${String(index + 1).padStart(2, '0')}` })));
    renderSheet('director');

    await screen.findByRole('link', { name: 'PA-12' });

    expect(screen.getAllByRole('link', { name: /^PA-/ })).toHaveLength(10);
    expect(screen.queryByRole('link', { name: 'PA-2' })).not.toBeInTheDocument();
  });

  it('unfolds the rest of the data of an edition without leaving the list', async () => {
    mockCourse([anEdition(3, { capacity: 25, registrationStart: '2099-01-10T00:00:00' })]);
    const user = userEvent.setup();
    renderSheet('director');

    await user.click(await screen.findByRole('button', { name: 'Ver detalle de PA-3' }));

    expect(screen.getByText('25 alumnos')).toBeInTheDocument();
    expect(screen.getByText(/10 .*2099 al —/)).toBeInTheDocument();
    expect(screen.getByTestId('path')).not.toHaveTextContent('comision=');
  });

  it('filters by phase and by code', async () => {
    mockCourse(EDITIONS);
    renderSheet('director');

    await userEvent.click(await screen.findByRole('button', { name: 'Finalizada 1' }));
    expect(screen.getByRole('link', { name: 'PA-1' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'PA-2' })).not.toBeInTheDocument();

    await userEvent.click(screen.getByRole('button', { name: 'Todas 3' }));
    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar comisión' }), 'pa-3');
    await vi.waitFor(() => expect(screen.queryByRole('link', { name: 'PA-2' })).not.toBeInTheDocument());
    expect(screen.getByRole('link', { name: 'PA-3' })).toBeInTheDocument();
  });

  it('opens the detail of an edition from its code and goes back to the table', async () => {
    mockCourse(EDITIONS);
    renderSheet('director');

    await userEvent.click(await screen.findByRole('link', { name: 'PA-3' }));
    expect(await screen.findByText('Este ciclo aún no tiene comisión cargada.')).toBeInTheDocument();
    expect(screen.getByTestId('path')).toHaveTextContent('?comision=3');

    await userEvent.click(screen.getByRole('link', { name: 'Volver a las comisiones' }));
    expect(await screen.findByRole('link', { name: 'PA-2' })).toBeInTheDocument();
  });

  it('takes the preceptor to the edition wizard with the course preloaded', async () => {
    mockCourse([]);
    renderSheet('preceptor');

    expect(await screen.findByText('Todavía no tiene comisiones')).toBeInTheDocument();
    await userEvent.click(await screen.findByRole('button', { name: 'Abrir comisión' }));

    expect(screen.getByTestId('path')).toHaveTextContent('/oferta-academica/nuevo-ciclo?courseId=10');
  });

  it.each(['director', 'subdirector'])('offers %s to open an edition', async (role) => {
    mockCourse(EDITIONS);
    renderSheet(role);

    await screen.findByRole('link', { name: 'PA-2' });
    await userEvent.click(await screen.findByRole('button', { name: 'Abrir comisión' }));

    expect(screen.getByTestId('path')).toHaveTextContent('/oferta-academica/nuevo-ciclo?courseId=10');
  });

  it('does not offer the administrative staff to open an edition', async () => {
    mockCourse(EDITIONS);
    renderSheet('administrativo');

    await screen.findByRole('link', { name: 'PA-2' });
    expect(screen.queryByRole('button', { name: 'Abrir comisión' })).not.toBeInTheDocument();
  });
});
