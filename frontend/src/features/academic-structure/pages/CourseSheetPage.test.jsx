import { beforeEach, describe, expect, it, vi } from 'vitest';
import { writeTabRole } from '@/lib/activeRole';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { takeContractDeviations } from '@/test/contract/withContract';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { axe } from '@/test/axe';
import { CourseEditRedirect } from '@/features/academic-structure/components/CourseEditRedirect';
import { CourseSheetPage } from './CourseSheetPage';

vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: { roles: ['ADMINISTRATIVO'] } }) }));

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

beforeEach(() => writeTabRole('ADMINISTRATIVO'));

const API = 'http://localhost:8080';

const COURSE = { id: 5, name: 'Primeros auxilios', status: 'ACTIVE', visibleInCatalog: false, capacity: 20 };

function renderPage() {
  return renderWithProviders(
    <Routes>
      <Route path="/gestion-academica/cursos/:id" element={<CourseSheetPage />} />
    </Routes>,
    { route: '/gestion-academica/cursos/5' },
  );
}

describe('CourseSheetPage load failure', () => {
  it('shows a load error with retry instead of not found when the course request fails', async () => {
    server.use(
      http.get(`${API}/courses/5`, () => new HttpResponse(null, { status: 500 })),
      http.get(`${API}/courses/5/subjects`, () => HttpResponse.json([])),
    );
    renderPage();
    await screen.findByText('No pudimos cargar el curso');
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
    expect(screen.queryByText('Curso no encontrado')).not.toBeInTheDocument();
  });

  it('shows not found with a back link on 404', async () => {
    server.use(
      http.get(`${API}/courses/5`, () => new HttpResponse(null, { status: 404 })),
      http.get(`${API}/courses/5/subjects`, () => HttpResponse.json([])),
    );
    renderPage();
    await screen.findByText('No encontramos lo que buscabas');
    expect(screen.getByRole('link', { name: 'Volver a cursos' })).toBeInTheDocument();
  });

  it('shows an error instead of an empty syllabus and hides add module when modules fail', async () => {
    server.use(
      http.get(`${API}/courses/5`, () => HttpResponse.json(COURSE)),
      http.get(`${API}/courses/5/subjects`, () => new HttpResponse(null, { status: 500 })),
    );
    renderPage();
    await screen.findByText('No pudimos cargar el temario');
    expect(screen.queryByText('Sin módulos')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Agregar módulo/ })).not.toBeInTheDocument();
  });
});

const SHEET = {
  id: 5,
  name: 'Primeros auxilios',
  status: 'ACTIVE',
  visibleInCatalog: false,
  capacity: 20,
  durationMonths: 3,
  durationHours: 40,
  price: { amount: '1000.00', currency: 'ARS' },
  teachingMode: 'ONLINE',
  schedule: 'Lunes 18hs',
  awardedTitle: 'Auxiliar',
  audienceAndOutcomes: 'Para quienes empiezan',
  admissionRequirements: 'Secundario completo',
};

const MODULES = [{
  id: 71,
  courseId: 5,
  name: 'Vendajes',
  sortOrder: 1,
  status: 'ACTIVE',
  weeklyWorkload: 4,
  evaluationSchemeId: null,
  gradingRuleSetId: null,
  periodType: null,
  gradePublicationCircuit: 'DIRECT',
}];

const ALL_EDIT_CODES = [
  'academicstructure.manage_courses',
  'academicstructure.change_course_status',
  'academicstructure.change_catalog_visibility',
  'academicstructure.manage_subjects',
];

function mockSheet(permissionCodes = ALL_EDIT_CODES, bodies = []) {
  server.use(
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })),
    http.get(`${API}/courses/5`, () => HttpResponse.json(SHEET)),
    http.get(`${API}/courses/5/subjects`, () => HttpResponse.json(MODULES)),
    http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json([])),
    http.put(`${API}/courses/5`, async ({ request }) => {
      bodies.push(await request.json());
      return HttpResponse.json(SHEET);
    }),
  );
}

describe('CourseSheetPage permissions', () => {
  it('shows the data without any action to a user without edit permissions', async () => {
    mockSheet([]);
    renderPage();

    expect(await screen.findByText('Secundario completo')).toBeInTheDocument();
    expect(await screen.findByText('Solo lectura.')).toBeInTheDocument();
    ['Editar', 'Desactivar', 'Publicar en catálogo', 'Subir imagen', 'Agregar módulo'].forEach((name) => {
      expect(screen.queryByRole('button', { name })).not.toBeInTheDocument();
    });
    expect(screen.queryByRole('link', { name: 'Programa' })).not.toBeInTheDocument();
  });

  it('offers the data actions but neither status nor catalog with only manage courses', async () => {
    mockSheet(['academicstructure.manage_courses']);
    renderPage();

    expect(await screen.findByRole('button', { name: 'Editar' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Subir imagen' })).toBeInTheDocument();
    expect(await screen.findByRole('button', { name: 'Agregar módulo' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Desactivar' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Publicar en catálogo' })).not.toBeInTheDocument();
    expect(screen.queryByText('Solo lectura.')).not.toBeInTheDocument();
  });

  it('offers every action with all the permissions', async () => {
    mockSheet();
    renderPage();

    expect(await screen.findByRole('button', { name: 'Desactivar' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Publicar en catálogo' })).toBeInTheDocument();
    expect(await screen.findByRole('link', { name: 'Programa' })).toHaveAttribute(
      'href',
      '/gestion-academica/cursos/5/modulos/71/programa',
    );
  });
});

describe('CourseSheetPage edition', () => {
  it('reviews and applies the changes, including the emptied texts', async () => {
    const bodies = [];
    mockSheet(ALL_EDIT_CODES, bodies);
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('button', { name: 'Editar' }));
    expect(screen.getByRole('button', { name: 'Desactivar' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Subir imagen' })).toBeDisabled();
    await user.clear(screen.getByLabelText('Título que otorga'));
    await user.clear(screen.getByLabelText('Requisitos de admisión'));
    await user.type(screen.getByLabelText('Requisitos de admisión'), 'Mayor de edad');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));
    await user.click(screen.getByRole('button', { name: 'Aplicar cambios' }));

    await vi.waitFor(() => expect(bodies).toHaveLength(1));
    expect(bodies[0]).toMatchObject({
      capacity: 20,
      durationHours: 40,
      price: { amount: '1000', currency: 'ARS' },
      awardedTitle: '',
      audienceAndOutcomes: 'Para quienes empiezan',
      admissionRequirements: 'Mayor de edad',
    });
    takeContractDeviations();
  });

  it('blocks the review when the price or the mode are emptied or the hours are invalid', async () => {
    mockSheet();
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('button', { name: 'Editar' }));
    await user.clear(screen.getByLabelText('Cuota mensual'));
    await user.selectOptions(screen.getByLabelText('Modalidad'), '');
    await user.clear(screen.getByLabelText('Carga horaria (horas)'));
    await user.type(screen.getByLabelText('Carga horaria (horas)'), '0');

    expect(screen.getByLabelText('Cuota mensual')).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByLabelText('Modalidad')).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByLabelText('Carga horaria (horas)')).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toBeDisabled();
  });

  it('keeps the changes when saving fails', async () => {
    mockSheet();
    server.use(http.put(`${API}/courses/5`, () => new HttpResponse(null, { status: 500 })));
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('button', { name: 'Editar' }));
    await user.type(screen.getByLabelText('Nombre'), ' II');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));
    await user.click(screen.getByRole('button', { name: 'Aplicar cambios' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Tus cambios siguen acá.');
    takeContractDeviations();
  });

  it('has no axe violations while editing', async () => {
    mockSheet();
    const user = userEvent.setup();
    const { container } = renderPage();

    await user.click(await screen.findByRole('button', { name: 'Editar' }));

    expect(await axe(container)).toHaveNoViolations();
  });
});

describe('CourseEditRedirect', () => {
  it('sends the old edit address to the course sheet', async () => {
    renderWithProviders(
      <Routes>
        <Route path="/gestion-academica/cursos/:id/editar" element={<CourseEditRedirect />} />
        <Route path="/gestion-academica/cursos/:id" element={<div>Ficha del curso</div>} />
      </Routes>,
      { route: '/gestion-academica/cursos/5/editar' },
    );

    expect(await screen.findByText('Ficha del curso')).toBeInTheDocument();
  });
});

describe('CourseSheetPage requests and waitlist', () => {
  it('shows the pending withdrawals and waitlist card in the course sheet', async () => {
    server.use(
      http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['enrollment.read_waitlists'] })),
      http.get(`${API}/courses/5`, () => HttpResponse.json(SHEET)),
      http.get(`${API}/courses/5/subjects`, () => HttpResponse.json(MODULES)),
      http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json([{
        id: 31, termId: 1, termName: '2027', programId: null, programName: null, courseId: 5, courseName: 'Primeros auxilios',
        status: 'APPROVED', createdByName: 'Preceptoría Uno', createdAt: '2027-01-02T10:00:00', submittedByName: null,
        submittedAt: null, decidedByName: null, decidedAt: null, rejectionReason: null, startDate: '2027-03-01',
        endDate: '2027-07-31', registrationStart: '2027-01-01', registrationEnd: '2027-03-01', teachingMode: 'IN_PERSON',
        capacity: 20, sectionCount: 1,
      }])),
      http.get(`${API}/waitlists`, () => HttpResponse.json({
        items: [{ kind: 'COURSE', id: 31, name: 'Primeros auxilios', termName: '2027', occupied: 20, waiting: 3 }],
        page: 0, size: 100, totalElements: 1,
      })),
    );

    renderPage();

    expect(await screen.findByRole('link', { name: 'Ver lista de espera' })).toBeInTheDocument();
    expect(screen.getByRole('region', { name: 'Solicitudes y espera' })).toBeInTheDocument();
  });
});
