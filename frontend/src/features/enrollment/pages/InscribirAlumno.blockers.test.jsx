import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes, useLocation } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { studentFixture } from '@/test/fixtures/students';
import { writeTabRole } from '@/lib/activeRole';
import { InscribirAlumno } from './InscribirAlumno';

beforeEach(() => writeTabRole('PRECEPTOR'));

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { roles: ['PRECEPTOR'], nombre: 'Paula', apellido: 'Ríos' } }),
}));

const API = 'http://localhost:8080';
const COURSE = { id: 5, name: 'Inglés B1', status: 'ACTIVE', registrationOpen: true, full: false, termId: 7 };
const SUBJECT = { id: 11, courseId: 5, name: 'Módulo 1', sortOrder: 1, status: 'ACTIVE', weeklyWorkload: 4, gradingRuleSetId: null, evaluationSchemeId: null, periodType: null, gradePublicationCircuit: 'DIRECT' };

function offer({ subjects, permissionCodes }) {
  server.use(
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })),
    http.get(`${API}/students/9`, () => HttpResponse.json(studentFixture({ id: 9, nombre: 'Valentina', apellido: 'Paz' }))),
    http.get(`${API}/courses`, () => HttpResponse.json([COURSE])),
    http.get(`${API}/courses/5/subjects`, () => HttpResponse.json(subjects)),
    http.get(`${API}/course-subjects/11/sections`, () => HttpResponse.json([])),
    http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json([])),
  );
}

function Destination() {
  const { pathname, search, state } = useLocation();
  return <p>{`${pathname}${search} | ${state?.from?.to}`}</p>;
}

function renderPage(route = '/alumnos/9/inscribir?tipo=curso&curso=5') {
  return renderWithProviders(
    <Routes>
      <Route path="/alumnos/:id/inscribir" element={<InscribirAlumno />} />
      <Route path="*" element={<Destination />} />
    </Routes>,
    { route },
  );
}

describe('InscribirAlumno blockers', () => {
  it('links a course without modules to its sheet and keeps the selection to come back', async () => {
    offer({ subjects: [], permissionCodes: ['academicstructure.manage_courses'] });
    renderPage();

    await userEvent.click(await screen.findByRole('link', { name: 'Cargar módulos' }));

    expect(screen.getByText('/gestion-academica/cursos/5?agregar=modulo | /alumnos/9/inscribir?tipo=curso&curso=5')).toBeInTheDocument();
  });

  it('says who loads the modules when the user cannot', async () => {
    offer({ subjects: [], permissionCodes: [] });
    renderPage();

    expect(await screen.findByText(/pedíselo a Dirección o Administración/)).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Cargar módulos' })).not.toBeInTheDocument();
    expect(screen.getByText('Faltan los módulos del curso.')).toBeInTheDocument();
  });

  it('offers to open a section when a module has none', async () => {
    offer({ subjects: [SUBJECT], permissionCodes: ['academicstructure.manage_offering_cycle'] });
    renderPage();

    expect(await screen.findByRole('link', { name: 'Abrir comisión' })).toHaveAttribute(
      'href',
      '/oferta-academica/nuevo-ciclo?courseId=5',
    );
  });

  it('says which choice is missing before reviewing', async () => {
    offer({ subjects: [], permissionCodes: [] });
    renderPage('/alumnos/9/inscribir?tipo=curso');

    expect(await screen.findByText('Falta elegir el curso.')).toBeInTheDocument();
  });
});
