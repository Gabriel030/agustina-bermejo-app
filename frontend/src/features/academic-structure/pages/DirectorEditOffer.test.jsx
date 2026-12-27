import { describe, expect, it } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PreceptorDetalleCarrera } from './PreceptorDetalleCarrera';
import { PreceptorDetalleCurso } from './PreceptorDetalleCurso';
import { CarreraEditarDatos } from './CarreraEditarDatos';
import { CursoEditarDatos } from './CursoEditarDatos';

const API = 'http://localhost:8080';

const PROGRAM = { id: 6, name: 'Gestión Ambiental', totalYears: 3, totalCreditsRequired: 30, level: 'UNDERGRADUATE', teachingMode: 'HYBRID', status: 'ACTIVE' };
const COURSE = { id: 10, name: 'Community Manager', durationMonths: 4, price: { amount: '15000', currency: 'ARS' }, capacity: 30, status: 'ACTIVE' };

function grantPermissions(permissionCodes) {
  server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })));
}

function mockOffer() {
  server.use(
    http.get(`${API}/programs/6`, () => HttpResponse.json(PROGRAM)),
    http.get(`${API}/courses/10`, () => HttpResponse.json(COURSE)),
    http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json([])),
  );
}

function renderProgramDetail(role) {
  return renderWithProviders(
    <Routes>
      <Route path={`/${role}/oferta-academica/carreras/:programaId`} element={<PreceptorDetalleCarrera />} />
      <Route path="/director/gestion-academica/carreras/:id/editar" element={<div>Formulario de carrera</div>} />
    </Routes>,
    { route: `/${role}/oferta-academica/carreras/6` },
  );
}

function renderCourseDetail(role) {
  return renderWithProviders(
    <Routes>
      <Route path={`/${role}/oferta-academica/cursos/:cursoId`} element={<PreceptorDetalleCurso />} />
      <Route path="/director/gestion-academica/cursos/:id/editar" element={<div>Formulario de curso</div>} />
    </Routes>,
    { route: `/${role}/oferta-academica/cursos/10` },
  );
}

describe('director editing the academic offer', () => {
  it('opens the program form when the director holds the manage programs permission', async () => {
    mockOffer();
    grantPermissions(['academicstructure.manage_programs']);
    renderProgramDetail('director');

    await userEvent.click(await screen.findByRole('button', { name: 'Editar datos' }));

    expect(await screen.findByText('Formulario de carrera')).toBeInTheDocument();
  });

  it('hides the program edit action when the director lacks the permission', async () => {
    mockOffer();
    grantPermissions([]);
    renderProgramDetail('director');

    await screen.findByText('Gestión Ambiental');
    expect(screen.queryByRole('button', { name: 'Editar datos' })).not.toBeInTheDocument();
  });

  it('opens the course form when the director holds the manage courses permission', async () => {
    mockOffer();
    grantPermissions(['academicstructure.manage_courses']);
    renderCourseDetail('director');

    await userEvent.click(await screen.findByRole('button', { name: 'Editar datos' }));

    expect(await screen.findByText('Formulario de curso')).toBeInTheDocument();
  });

  it('hides the course edit action when the director lacks the permission', async () => {
    mockOffer();
    grantPermissions(['academicstructure.manage_programs']);
    renderCourseDetail('director');

    await screen.findByText('Community Manager');
    expect(screen.queryByRole('button', { name: 'Editar datos' })).not.toBeInTheDocument();
  });

  it('never offers the edit action to the preceptor even with the permission', async () => {
    mockOffer();
    grantPermissions(['academicstructure.manage_programs']);
    renderProgramDetail('preceptor');

    await screen.findByText('Gestión Ambiental');
    expect(screen.queryByRole('button', { name: 'Editar datos' })).not.toBeInTheDocument();
  });

  it('saves the program name and returns the director to the program detail in the academic offer', async () => {
    let body = null;
    server.use(
      http.get(`${API}/programs/6`, () => HttpResponse.json(PROGRAM)),
      http.put(`${API}/programs/6`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(PROGRAM);
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(
      <Routes>
        <Route path="/director/gestion-academica/carreras/:id/editar" element={<CarreraEditarDatos />} />
        <Route path="/director/oferta-academica/carreras/:id" element={<div>Detalle en oferta</div>} />
      </Routes>,
      { route: '/director/gestion-academica/carreras/6/editar' },
    );

    const name = await screen.findByDisplayValue('Gestión Ambiental');
    await user.clear(name);
    await user.type(name, 'Gestión Ambiental y Territorio');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    await waitFor(() => expect(body?.name).toBe('Gestión Ambiental y Territorio'));
    expect(await screen.findByText('Detalle en oferta')).toBeInTheDocument();
  });

  it('cancels the course edition back to the course detail in the academic offer', async () => {
    server.use(http.get(`${API}/courses/10`, () => HttpResponse.json(COURSE)));
    const user = userEvent.setup();
    renderWithProviders(
      <Routes>
        <Route path="/director/gestion-academica/cursos/:id/editar" element={<CursoEditarDatos />} />
        <Route path="/director/oferta-academica/cursos/:id" element={<div>Detalle de curso en oferta</div>} />
      </Routes>,
      { route: '/director/gestion-academica/cursos/10/editar' },
    );

    await screen.findByDisplayValue('Community Manager');
    await user.click(screen.getByRole('button', { name: 'Cancelar' }));

    expect(await screen.findByText('Detalle de curso en oferta')).toBeInTheDocument();
  });
});
