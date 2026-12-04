import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { installFixedClock } from '@/test/fixedClock';
import { errorBody } from '@/test/fixtures/errors';
import { Catalogo } from '@/features/enrollment/pages/Catalogo';

const authState = vi.hoisted(() => ({ roles: ['ALUMNO'] }));

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ roles: authState.roles }),
}));

const API = 'http://localhost:8080';
const HERO_NAME = { name: 'Novedades de la oferta académica' };

installFixedClock();

const closingProgram = { id: 1, name: 'Licenciatura en Administración', area: 'BUSINESS_ADMINISTRATION', level: 'BACHELOR', totalYears: 4, teachingMode: 'IN_PERSON' };
const secondClosingProgram = { id: 2, name: 'Diplomatura en Marketing Digital', area: 'BUSINESS_ADMINISTRATION', level: 'DIPLOMA', totalYears: 1, teachingMode: 'VIRTUAL' };
const newProgram = { id: 3, name: 'Licenciatura en Diseño de Experiencias', area: 'DESIGN', level: 'BACHELOR', totalYears: 4, teachingMode: 'IN_PERSON', catalogPublishedAt: '2026-11-01T15:00:00Z' };
const undergraduateProgram = { id: 4, name: 'Tecnicatura en Seguridad', area: 'TECHNOLOGY', level: 'UNDERGRADUATE', totalYears: 3, teachingMode: 'IN_PERSON', catalogPublishedAt: '2026-11-04T15:00:00Z' };
const course = { id: 7, name: 'Fotografía digital', area: 'DESIGN', durationMonths: 3, teachingMode: 'IN_PERSON' };

const upcomingSession = {
  id: 5,
  title: 'Diseño: salida laboral',
  modality: 'ONLINE',
  status: 'SCHEDULED',
  scheduledAt: '2026-11-19T21:00:00Z',
  capacity: 20,
  registeredByMe: false,
  registrationCount: 8,
};

function renderCatalogo(route = '/catalogo') {
  return renderWithProviders(
    <Routes>
      <Route path="/catalogo" element={<Catalogo />} />
    </Routes>,
    { route },
  );
}

function serve({ programs = [], courses = [], cohorts = {}, sessions = [] } = {}) {
  const served = { sessionCalls: 0 };
  server.use(
    http.get(`${API}/programs`, () => HttpResponse.json(programs)),
    http.get(`${API}/courses`, () => HttpResponse.json(courses)),
    http.get(`${API}/programs/:id/cohorts`, ({ params }) => HttpResponse.json(cohorts[params.id] ?? [])),
    http.get(`${API}/informative-sessions`, () => {
      served.sessionCalls += 1;
      return typeof sessions === 'function' ? sessions() : HttpResponse.json(sessions);
    }),
  );
  return served;
}

const closesOn = (admissionEnd) => [{ id: 1, label: 'Marzo', admissionOpen: true, admissionEnd }];

function slideTitles() {
  const hero = screen.getByRole('region', HERO_NAME);
  return within(hero).getAllByRole('heading', { level: 2, hidden: true }).map((heading) => heading.textContent);
}

describe('Catalogo hero', () => {
  beforeEach(() => {
    authState.roles = ['ALUMNO'];
  });

  it('shows the slides in order: closings, the session and the new career', async () => {
    serve({
      programs: [newProgram, secondClosingProgram, closingProgram],
      cohorts: { 1: closesOn('2026-11-15'), 2: closesOn('2026-11-08') },
      sessions: [upcomingSession],
    });
    renderCatalogo();

    const hero = await screen.findByRole('region', HERO_NAME);
    const slides = within(hero).getAllByRole('group', { hidden: true });
    expect(slides).toHaveLength(4);
    expect(within(hero).getAllByRole('heading', { level: 2, hidden: true }).map((heading) => heading.textContent)).toEqual([
      'Diplomatura en Marketing Digital',
      'Licenciatura en Administración',
      'Diseño: salida laboral',
      'Licenciatura en Diseño de Experiencias',
    ]);
    expect(within(slides[0]).getByText('Inscripciones cierran')).toBeInTheDocument();
    expect(within(slides[0]).getByText('08/11')).toBeInTheDocument();
    expect(within(slides[0]).getByText('Faltan 3 días')).toBeInTheDocument();
    expect(within(slides[2]).getByText('Charla informativa')).toBeInTheDocument();
    expect(within(slides[3]).getByText('Nueva carrera')).toBeInTheDocument();
    expect(within(slides[3]).getByText('Publicada hace 4 días')).toBeInTheDocument();
  });

  it('links each slide to its destination through one call to action', async () => {
    serve({
      programs: [closingProgram, newProgram],
      cohorts: { 1: closesOn('2026-11-15') },
      sessions: [upcomingSession],
    });
    renderCatalogo();

    const hero = await screen.findByRole('region', HERO_NAME);
    const links = within(hero).getAllByRole('link', { hidden: true });
    expect(links.map((link) => [link.textContent, link.getAttribute('href')])).toEqual([
      ['Inscribirme ahora', '/catalogo/carreras/1'],
      ['Reservar mi lugar', '/alumno/reuniones-informativas'],
      ['Ver carrera', '/catalogo/carreras/3'],
    ]);
  });

  it('always keeps the session when there are more candidates than slots', async () => {
    serve({
      programs: [closingProgram, secondClosingProgram, newProgram],
      cohorts: { 1: closesOn('2026-11-06'), 2: closesOn('2026-11-07') },
      sessions: [upcomingSession],
    });
    renderCatalogo();

    await screen.findByRole('region', HERO_NAME);
    expect(slideTitles()).toContain('Diseño: salida laboral');
    expect(slideTitles()).toHaveLength(4);
  });

  it('shows the session details of the next scheduled session only', async () => {
    serve({
      programs: [closingProgram],
      cohorts: { 1: closesOn('2026-11-15') },
      sessions: [{ ...upcomingSession, id: 6, title: 'Charla general', scheduledAt: '2026-12-10T21:00:00Z' }, upcomingSession],
    });
    renderCatalogo();

    await screen.findByRole('region', HERO_NAME);
    expect(slideTitles()).toEqual(['Licenciatura en Administración', 'Diseño: salida laboral']);
    const slide = within(screen.getByRole('region', HERO_NAME)).getAllByRole('group', { hidden: true })[1];
    expect(within(slide).getByText('19')).toBeInTheDocument();
    expect(within(slide).getByText('nov · Jue 18:00 h')).toBeInTheDocument();
    expect(within(slide).getByText('Online')).toBeInTheDocument();
    expect(within(slide).getByText('Quedan 12 lugares')).toBeInTheDocument();
  });

  it('shows a full session with a disabled call to action and the reason visible', async () => {
    serve({ sessions: [{ ...upcomingSession, capacity: 8 }] });
    renderCatalogo();

    const hero = await screen.findByRole('region', HERO_NAME);
    expect(within(hero).getByText('Completa')).toBeInTheDocument();
    const cta = within(hero).getByRole('button', { name: 'Reservar mi lugar' });
    expect(cta).toHaveAttribute('aria-disabled', 'true');
    expect(cta).not.toBeDisabled();
    expect(cta).toHaveAccessibleDescription('Esta charla ya no tiene lugares.');
    cta.focus();
    expect(cta).toHaveFocus();
    await userEvent.click(cta);
    expect(window.location.pathname).not.toBe('/alumno/reuniones-informativas');
    expect(within(hero).queryByRole('link')).not.toBeInTheDocument();
  });

  it('shows a booked session with a link to the reservation', async () => {
    serve({ sessions: [{ ...upcomingSession, capacity: 8, registeredByMe: true }] });
    renderCatalogo();

    const hero = await screen.findByRole('region', HERO_NAME);
    expect(within(hero).getByText('Ya reservaste')).toBeInTheDocument();
    expect(within(hero).queryByText('Completa')).not.toBeInTheDocument();
    expect(within(hero).getByRole('link', { name: 'Ver mi reserva' })).toHaveAttribute('href', '/alumno/reuniones-informativas');
  });

  it('does not show the strip that the hero replaced', async () => {
    serve({ sessions: [upcomingSession] });
    renderCatalogo();

    await screen.findByRole('region', HERO_NAME);
    expect(screen.queryByRole('complementary', { name: 'Próxima reunión informativa' })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Ver reuniones' })).not.toBeInTheDocument();
  });

  it.each([['an applicant without roles', []], ['a staff member', ['DIRECTOR']]])(
    'does not request nor show the session to %s but keeps the other slides',
    async (_label, roles) => {
      authState.roles = roles;
      const served = serve({ programs: [closingProgram], cohorts: { 1: closesOn('2026-11-15') }, sessions: [upcomingSession] });
      renderCatalogo();

      await screen.findByRole('region', HERO_NAME);
      expect(slideTitles()).toEqual(['Licenciatura en Administración']);
      expect(served.sessionCalls).toBe(0);
    },
  );

  it('keeps the other slides when the sessions fail', async () => {
    serve({
      programs: [closingProgram],
      cohorts: { 1: closesOn('2026-11-15') },
      sessions: () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 }),
    });
    renderCatalogo();

    await screen.findByRole('region', HERO_NAME);
    expect(slideTitles()).toEqual(['Licenciatura en Administración']);
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('omits the slide of a career whose cohorts fail to load', async () => {
    serve({ programs: [closingProgram, newProgram], sessions: [] });
    server.use(http.get(`${API}/programs/1/cohorts`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderCatalogo();

    await screen.findByRole('region', HERO_NAME);
    expect(slideTitles()).toEqual(['Licenciatura en Diseño de Experiencias']);
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('never shows the undergraduate label on a slide', async () => {
    serve({ programs: [undergraduateProgram] });
    renderCatalogo();

    await screen.findByRole('heading', { level: 2, name: 'Tecnicatura en Seguridad' });
    const hero = screen.getByRole('region', { ...HERO_NAME, hidden: true });
    expect(within(hero).queryByText('Pregrado')).not.toBeInTheDocument();
    expect(within(hero).getByText('Tecnología')).toBeInTheDocument();
  });

  it('is not rendered without anything to announce and leaves no gap', async () => {
    serve({ programs: [closingProgram], cohorts: { 1: [] } });
    renderCatalogo();

    await screen.findByText('Licenciatura en Administración');
    await waitFor(() => expect(screen.queryByRole('status', { name: 'Cargando novedades' })).not.toBeInTheDocument());
    expect(screen.queryByRole('region', HERO_NAME)).not.toBeInTheDocument();
  });

  it('reserves no height while loading when no slide is guaranteed', async () => {
    authState.roles = ['VISITANTE'];
    serve({ programs: [closingProgram] });
    server.use(http.get(`${API}/programs/:id/cohorts`, () => new Promise(() => {})));
    renderCatalogo();

    await screen.findByText('Licenciatura en Administración');
    expect(screen.queryByRole('status', { name: 'Cargando novedades' })).not.toBeInTheDocument();
  });

  it('does not retry the cohorts so a failure ends the loading state', async () => {
    const served = { cohortCalls: 0 };
    serve({ programs: [closingProgram], sessions: [upcomingSession] });
    server.use(
      http.get(`${API}/programs/:id/cohorts`, () => {
        served.cohortCalls += 1;
        return HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 });
      }),
    );
    renderCatalogo();

    const hero = await screen.findByRole('region', HERO_NAME);
    expect(within(hero).getByText('Diseño: salida laboral')).toBeInTheDocument();
    expect(served.cohortCalls).toBe(1);
  });

  it('shows a loading placeholder while the session loads and retires it when nothing is left to show', async () => {
    let releaseSessions;
    serve({ programs: [closingProgram], cohorts: { 1: [] } });
    server.use(
      http.get(
        `${API}/informative-sessions`,
        () =>
          new Promise((resolve) => {
            releaseSessions = () => resolve(HttpResponse.json([]));
          }),
      ),
    );
    renderCatalogo();

    await screen.findByText('Licenciatura en Administración');
    expect(await screen.findByRole('status', { name: 'Cargando novedades' })).toBeInTheDocument();
    expect(screen.queryByRole('region', HERO_NAME)).not.toBeInTheDocument();

    releaseSessions();
    await waitFor(() => expect(screen.queryByRole('status', { name: 'Cargando novedades' })).not.toBeInTheDocument());
    expect(screen.queryByRole('region', HERO_NAME)).not.toBeInTheDocument();
  });

  it('shows a loading placeholder while the sources load when the session is guaranteed', async () => {
    serve({ programs: [closingProgram], sessions: [upcomingSession] });
    server.use(http.get(`${API}/programs/:id/cohorts`, () => new Promise(() => {})));
    renderCatalogo();

    expect(await screen.findByRole('status', { name: 'Cargando novedades' })).toBeInTheDocument();
  });

  it('shows the offering error state and no hero when the offering fails', async () => {
    server.use(http.get(`${API}/programs`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    serve({ sessions: [upcomingSession] });
    server.use(http.get(`${API}/programs`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderCatalogo();

    expect(await screen.findByText('No pudimos cargar la oferta')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
    expect(screen.queryByRole('region', { ...HERO_NAME, hidden: true })).not.toBeInTheDocument();
  });

  it.each([
    ['an area', '/catalogo?area=DESIGN'],
    ['a level', '/catalogo?level=BACHELOR'],
    ['courses', '/catalogo?level=COURSE'],
    ['a search', '/catalogo?q=diseno'],
  ])('is not rendered nor requested with %s selected', async (_label, route) => {
    const served = serve({ programs: [newProgram], courses: [course], sessions: [upcomingSession] });
    renderCatalogo(route);

    await screen.findAllByRole('heading', { level: 3 });
    expect(served.sessionCalls).toBe(0);
    expect(screen.queryByRole('region', { ...HERO_NAME, hidden: true })).not.toBeInTheDocument();
  });

  it('is not rendered on my applications', async () => {
    const served = serve({ programs: [newProgram], sessions: [upcomingSession] });
    server.use(
      http.get(`${API}/me/program-enrollment-applications`, () => HttpResponse.json([])),
      http.get(`${API}/me/course-enrollment-applications`, () => HttpResponse.json([])),
    );
    renderCatalogo('/catalogo?tab=mis-solicitudes');

    expect(await screen.findByRole('heading', { level: 1, name: 'Mis solicitudes' })).toBeInTheDocument();
    expect(served.sessionCalls).toBe(0);
    expect(screen.queryByRole('region', HERO_NAME)).not.toBeInTheDocument();
  });

  it('stops after the user moves to another slide', async () => {
    serve({ programs: [newProgram], sessions: [upcomingSession] });
    const user = userEvent.setup();
    renderCatalogo();

    const hero = await screen.findByRole('region', HERO_NAME);
    await user.click(within(hero).getByRole('button', { name: 'Diapositiva siguiente' }));

    expect(within(hero).getByRole('button', { name: 'Reanudar rotación automática' })).toBeInTheDocument();
    expect(within(hero).getByRole('group', { name: '2 de 2' })).not.toHaveAttribute('aria-hidden');
  });
});
