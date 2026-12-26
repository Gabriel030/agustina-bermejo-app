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
  it('given a course module with a published program, when it opens, then the core fields show and the rest of the fields sit under Más rubros', async () => {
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

    expect(await screen.findByText('Primeros auxilios · Reanimación')).toBeInTheDocument();
    expect(await screen.findByLabelText('Síntesis')).toHaveValue('Síntesis del módulo');
    expect(screen.queryByLabelText('Campo de formación o trayecto')).not.toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Más rubros' }));

    expect(screen.getByLabelText('Campo de formación o trayecto')).toBeInTheDocument();
    expect(screen.getByLabelText('Perfil docente')).toBeInTheDocument();
  });

  it('given a course module without any program, when it opens, then publishing is disabled until a draft is saved', async () => {
    mockCourseModule(syllabusViewFixture());
    mountCourseModule();

    expect(await screen.findByRole('button', { name: 'Publicar' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Guardar borrador' })).toBeEnabled();
  });
});
