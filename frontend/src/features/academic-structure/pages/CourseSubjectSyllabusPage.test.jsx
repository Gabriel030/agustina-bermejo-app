import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { syllabusVersionFixture, syllabusViewFixture, syllabusVersionSummaryFixture } from '@/test/fixtures/syllabus';
import { CourseSubjectSyllabusPage } from './CourseSubjectSyllabusPage';

const API = 'http://localhost:8080';
const COURSE = { id: 5, name: 'Primeros auxilios', status: 'ACTIVE', visibleInCatalog: false, capacity: 20 };
const MODULE = {
  id: 50,
  courseId: 5,
  name: 'Reanimación',
  status: 'ACTIVE',
  sortOrder: 1,
  weeklyWorkload: 4,
  periodType: 'ANNUAL',
  evaluationSchemeId: null,
  gradePublicationCircuit: 'MANUAL',
  gradingRuleSetId: null,
};

function mountCourseModule() {
  return renderWithProviders(
    <Routes>
      <Route path="/administrativo/gestion-academica/cursos/:courseId/modulos/:courseSubjectId/programa" element={<CourseSubjectSyllabusPage />} />
    </Routes>,
    { route: '/administrativo/gestion-academica/cursos/5/modulos/50/programa' },
  );
}

function mockCourseModule(view) {
  server.use(
    http.get(`${API}/courses/5`, () => HttpResponse.json(COURSE)),
    http.get(`${API}/courses/5/subjects`, () => HttpResponse.json([MODULE])),
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['academicstructure.manage_courses'] })),
    http.get(`${API}/course-subjects/50/syllabus`, () => HttpResponse.json(view)),
  );
}

describe('CourseSubjectSyllabusPage', () => {
  it('given a course module with a published program, when it opens, then the core rubros show and the rest sit under Más rubros', async () => {
    const user = userEvent.setup();
    const published = syllabusVersionFixture({ number: 1, introduction: 'Síntesis del módulo' });
    mockCourseModule(
      syllabusViewFixture({
        relation: 'OWN',
        syllabusId: 60,
        current: published,
        versions: [syllabusVersionSummaryFixture(published)],
      }),
    );
    mountCourseModule();

    expect(await screen.findByRole('heading', { level: 1, name: 'Reanimación' })).toBeInTheDocument();
    expect(await screen.findByText('Síntesis del módulo')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Más rubros' })).toHaveAttribute('aria-expanded', 'false');
    expect(screen.getByText('Formación, carga horaria, prácticas, entorno y perfil docente · 2 de 5 cargados')).toBeInTheDocument();
    expect(screen.queryByText('Perfil docente')).not.toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Más rubros' }));

    expect(screen.getByRole('button', { name: 'Ocultar más rubros' })).toHaveAttribute('aria-expanded', 'true');
    expect(screen.getByText('Perfil docente')).toBeInTheDocument();
  });

  it('given a course module without any program, when the user starts loading one, then the blank editor opens', async () => {
    const user = userEvent.setup();
    mockCourseModule(syllabusViewFixture());
    mountCourseModule();

    expect(await screen.findByText('Este módulo todavía no tiene programa')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Empezar a cargar el programa' }));

    expect(await screen.findByRole('textbox', { name: 'Síntesis introductoria' })).toBeEnabled();
    expect(screen.getByRole('button', { name: 'Publicar versión 1' })).toBeEnabled();
  });

  it('given a user who cannot manage courses and a module without program, when it opens, then it explains who loads it and offers no editing', async () => {
    mockCourseModule(syllabusViewFixture());
    server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: [] })));
    mountCourseModule();

    expect(await screen.findByText('Lo carga quien administra la estructura académica.')).toBeInTheDocument();
    expect(screen.getByText('Tu rol puede ver el programa pero no cargarlo.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Empezar a cargar el programa' })).not.toBeInTheDocument();
  });
});
