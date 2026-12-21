import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithAppCache } from '@/test/renderWithAppCache';
import { errorBody } from '@/test/fixtures/errors';
import { contractList } from '@/test/fixtures/fromContract';
import { myNewsItem } from '@/test/mocks/newsItemHandlers';
import { DocenteInicio, PreceptorInicio } from '@/features/workspace/pages/StaffHome';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: ['PRECEPTOR'] } }),
}));

const API = 'http://localhost:8080';
const daysAgo = (days) => new Date(Date.now() - days * 86400000).toISOString();
const dateOnly = (days) => daysAgo(days).slice(0, 10);
const tomorrow = () => new Date(Date.now() + 86400000).toISOString();
const WEEKDAYS = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];
const tomorrowWeekday = () => WEEKDAYS[new Date(Date.now() + 86400000).getDay()];
const todayWeekday = () => WEEKDAYS[new Date().getDay()];

const PRECEPTOR_SOURCES = {
  '/holidays': () => [],
  '/terms': () => [],
  '/exam-boards': () => [{ id: 1, examDate: tomorrow(), status: 'SCHEDULED', subjectName: 'Didáctica' }],
  '/program-enrollment-applications/pending': () => [{ requestedAt: daysAgo(5), admissionInvoice: null }],
  '/attendance/justifications': () => [{ classDate: dateOnly(4) }],
  '/attendance/change-requests': () => [{ createdAt: daysAgo(1) }],
};

const TEACHER_SOURCES = {
  '/holidays': () => [],
  '/terms': () => [],
  '/exam-boards': () => [{ id: 1, examDate: tomorrow(), status: 'SCHEDULED', subjectName: 'Didáctica' }],
  '/me/section-evaluation-configs': () => [
    { id: 1, status: 'DRAFT', sectionKind: 'PROGRAM', evaluationConfigDeadline: dateOnly(3) },
    { id: 2, status: 'DRAFT', sectionKind: 'PROGRAM', evaluationConfigDeadline: dateOnly(-30) },
    { id: 3, status: 'DRAFT', sectionKind: 'COURSE', evaluationConfigDeadline: null },
    { id: 4, status: 'APPROVED', sectionKind: 'PROGRAM', evaluationConfigDeadline: dateOnly(10) },
  ],
  '/me/teaching-sections': () => [
    {
      id: 1,
      closed: false,
      subjectName: 'Gestión Cultural',
      sectionName: 'DM01',
      termEndDate: `${dateOnly(-60)}T00:00:00`,
      slots: [{ dayOfWeek: tomorrowWeekday(), startTime: '18:00:00', endTime: '20:00:00', classroomName: 'A' }],
    },
    {
      id: 2,
      closed: false,
      subjectName: 'Taller de Hoy',
      sectionName: 'TH01',
      termEndDate: `${dateOnly(-60)}T00:00:00`,
      slots: [{ dayOfWeek: todayWeekday(), startTime: '07:00:00', endTime: '23:59:00', classroomName: 'B' }],
    },
  ],
  '/me/teaching-sections/progress': () => [
    { sectionId: 1, kind: 'PROGRAM', unpublishedGradeCount: 3, unpublishedAssessmentName: 'Parcial 1', lastUntakenClassDate: null, result: null },
    { sectionId: 2, kind: 'PROGRAM', unpublishedGradeCount: 0, unpublishedAssessmentName: null, lastUntakenClassDate: dateOnly(2), result: null },
    { sectionId: 3, kind: 'COURSE', unpublishedGradeCount: 0, unpublishedAssessmentName: null, lastUntakenClassDate: null, result: null },
  ],
};

function serve(sources, { empty = false, failing = [] } = {}) {
  server.use(
    ...Object.entries(sources).map(([path, build]) =>
      http.get(`${API}${path}`, () => {
        if (failing.includes(path)) return HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 });
        return HttpResponse.json(contractList(path, empty ? [] : build()));
      }),
    ),
  );
}

async function readyCard(title) {
  return waitFor(() => {
    const element = screen.getByRole('article', { name: title });
    if (element.querySelector('[aria-busy]')) throw new Error('card still loading');
    return element;
  });
}

describe('staff home news carousel', () => {
  it.each([
    ['preceptor', PreceptorInicio, PRECEPTOR_SOURCES],
    ['docente', DocenteInicio, TEACHER_SOURCES],
  ])('showsThePublishedNewsOnTheTopOfThe%sHome', async (role, Home, sources) => {
    serve(sources);
    server.use(http.get(`${API}/me/news-items`, () => HttpResponse.json([myNewsItem()])));
    renderWithAppCache(<Home />, { route: `/${role}/inicio` });
    const carousel = await screen.findByRole('region', { name: 'Novedades del instituto' });
    const heading = await screen.findByRole('heading', { level: 1 });
    expect(carousel.compareDocumentPosition(heading) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(within(carousel).getByRole('heading', { level: 2, name: 'Muestra anual de producciones' })).toBeInTheDocument();
  });

  it('takesNoSpaceWhenThereAreNoNews', async () => {
    serve(PRECEPTOR_SOURCES);
    renderWithAppCache(<PreceptorInicio />, { route: '/preceptor/inicio' });
    await readyCard('Justificaciones');
    expect(screen.queryByRole('region', { name: 'Novedades del instituto' })).not.toBeInTheDocument();
  });
});

describe('PreceptorInicio', () => {
  it('lists each pending type with its count and links to its listing', async () => {
    serve(PRECEPTOR_SOURCES);
    server.use(http.get(`${API}/students`, () => HttpResponse.json({ items: [], page: 0, size: 1, totalElements: 4 })));
    server.use(http.get(`${API}/waitlists`, () => HttpResponse.json({ items: [{ kind: 'COURSE', id: 3, name: 'Cosmetología Facial', termName: 'Cohorte marzo 2027', capacity: 25, occupied: 24, free: 1, waiting: 3, nextExpiry: null }], page: 0, size: 20, totalElements: 1 })));
    renderWithAppCache(<PreceptorInicio />, { route: '/preceptor/inicio' });
    const justifications = await readyCard('Justificaciones');
    expect(within(justifications).getByText('1')).toBeInTheDocument();
    expect(within(justifications).getByText('1 con más de 3 días')).toBeInTheDocument();
    expect(within(justifications).getByRole('link', { name: 'Justificaciones' })).toHaveAttribute('href', '/preceptor/solicitudes-de-asistencia?tab=justificaciones');
    const applications = await screen.findByRole('link', { name: /Solicitudes de ingreso/ });
    expect(applications).toHaveTextContent('1');
    expect(applications).toHaveAttribute('href', '/preceptor/solicitudes-de-ingreso');
    expect(screen.getByRole('region', { name: 'Alumnos en riesgo' })).toBeInTheDocument();
    const documents = await readyCard('Documentación pendiente');
    expect(within(documents).getByText('4')).toBeInTheDocument();
    expect(within(documents).getByText('Les falta al menos un documento')).toBeInTheDocument();
    expect(within(documents).getByText('Ver en el padrón')).toBeInTheDocument();
    expect(within(documents).getByRole('link', { name: 'Documentación pendiente' })).toHaveAttribute('href', '/preceptor/alumnos?documentacion=pendiente');
    const waitlists = await screen.findByRole('link', { name: /Listas de espera con cupo libre/ });
    expect(waitlists).toHaveTextContent('1');
    expect(waitlists).toHaveAttribute('href', '/preceptor/inscripciones/listas-de-espera?withFreeSeat=true');
    expect(within(justifications).getByText('Ver solicitudes')).toBeInTheDocument();
    expect(justifications.className).not.toContain('border-highlight');
  });

  it('starts with the oldest pending item', async () => {
    serve(PRECEPTOR_SOURCES);
    renderWithAppCache(<PreceptorInicio />, { route: '/preceptor/inicio' });
    await readyCard('Justificaciones');
    await screen.findByRole('link', { name: /Solicitudes de ingreso/ });
    expect(await screen.findByRole('link', { name: 'Empezar por lo más urgente' })).toHaveAttribute('href', '/preceptor/solicitudes-de-ingreso');
  });

  it('links upcoming exam boards to the preceptor exam boards screen', async () => {
    serve(PRECEPTOR_SOURCES);
    renderWithAppCache(<PreceptorInicio />, { route: '/preceptor/inicio' });
    const links = await screen.findAllByRole('link', { name: /Didáctica/ });
    links.forEach((link) => expect(link).toHaveAttribute('href', '/preceptor/mesas-de-examen'));
  });

  it('says everything is up to date when nothing is pending', async () => {
    serve(PRECEPTOR_SOURCES, { empty: true });
    renderWithAppCache(<PreceptorInicio />, { route: '/preceptor/inicio' });
    expect(await screen.findByText('Todo al día')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Empezar por lo más urgente' })).not.toBeInTheDocument();
  });

  it('keeps the other cards usable when one fails and offers a retry', async () => {
    serve(PRECEPTOR_SOURCES, { failing: ['/attendance/justifications'] });
    renderWithAppCache(<PreceptorInicio />, { route: '/preceptor/inicio' });
    const alert = await screen.findByRole('alert');
    expect(within(alert.closest('article')).getByRole('button', { name: /Reintentar/ })).toBeInTheDocument();
    expect(await screen.findByRole('link', { name: /Solicitudes de ingreso/ })).toHaveTextContent('1');
  });

  it('shows the strip with the pending types as buttons and the boards that need attention', async () => {
    serve(PRECEPTOR_SOURCES);
    renderWithAppCache(<PreceptorInicio />, { route: '/preceptor/inicio' });
    const strip = await screen.findByRole('region', { name: 'Estado de los demás pendientes' });
    expect(within(strip).getByText('Con pendientes')).toBeInTheDocument();
    expect(within(strip).getByRole('link', { name: /Solicitudes de ingreso/ })).toBeInTheDocument();
    expect(await screen.findByRole('region', { name: 'Mesas de examen que necesitan atención' })).toBeInTheDocument();
  });
});

describe('DocenteInicio', () => {
  it('counts only unsent evaluation configurations of careers with support text and a link label', async () => {
    serve(TEACHER_SOURCES);
    renderWithAppCache(<DocenteInicio />, { route: '/docente/inicio' });
    const card = await readyCard('Evaluaciones sin enviar');
    expect(within(card).getByText('2')).toBeInTheDocument();
    expect(within(card).getByRole('link', { name: 'Evaluaciones sin enviar' })).toHaveAttribute('href', '/docente/mis-comisiones');
    expect(within(card).getByText(/Enviá la evaluación de cada comisión/)).toBeInTheDocument();
    expect(within(card).getByText('Ver comisiones')).toBeInTheDocument();
  });

  it('shows the overdue count in the footer without a highlighted border', async () => {
    serve(TEACHER_SOURCES);
    renderWithAppCache(<DocenteInicio />, { route: '/docente/inicio' });
    const card = await readyCard('Evaluaciones sin enviar');
    expect(card.className).not.toContain('border-highlight');
    expect(within(card).getByText('Fuera de plazo: 1')).toBeInTheDocument();
  });

  it('counts sections with unpublished grades and classes of today and links each to its screen', async () => {
    serve(TEACHER_SOURCES);
    renderWithAppCache(<DocenteInicio />, { route: '/docente/inicio' });
    const grades = await readyCard('Notas sin publicar');
    expect(within(grades).getByText('1')).toBeInTheDocument();
    expect(within(grades).getByRole('link', { name: 'Notas sin publicar' })).toHaveAttribute('href', '/docente/mis-comisiones');
    const attendance = await readyCard('Asistencia de hoy');
    expect(within(attendance).getByText('1')).toBeInTheDocument();
    expect(within(attendance).getByText('Pasar lista')).toBeInTheDocument();
    expect(within(attendance).getByRole('link', { name: 'Asistencia de hoy' })).toHaveAttribute('href', '/docente/tomar-asistencia');
  });

  it('always shows the three cards in a fixed order', async () => {
    serve(TEACHER_SOURCES);
    renderWithAppCache(<DocenteInicio />, { route: '/docente/inicio' });
    await readyCard('Asistencia de hoy');
    await readyCard('Notas sin publicar');
    await readyCard('Evaluaciones sin enviar');
    const titles = screen.getAllByRole('article').map((article) => article.getAttribute('aria-label'));
    expect(titles.slice(0, 3)).toEqual(['Evaluaciones sin enviar', 'Notas sin publicar', 'Asistencia de hoy']);
  });

  it('starts with the unsent configurations and shows no attendance risk card', async () => {
    serve(TEACHER_SOURCES);
    renderWithAppCache(<DocenteInicio />, { route: '/docente/inicio' });
    await readyCard('Evaluaciones sin enviar');
    expect(await screen.findByRole('link', { name: 'Empezar por lo más urgente' })).toHaveAttribute('href', '/docente/mis-comisiones');
    expect(screen.queryByRole('region', { name: 'Alumnos en riesgo' })).not.toBeInTheDocument();
  });

  it('links upcoming exam boards to the teacher exam boards screen', async () => {
    serve(TEACHER_SOURCES);
    renderWithAppCache(<DocenteInicio />, { route: '/docente/inicio' });
    expect(await screen.findByRole('link', { name: /Didáctica/ })).toHaveAttribute('href', '/docente/mesas-de-examen');
  });

  it('lists the next classes of the teacher sections linked to taking attendance', async () => {
    serve(TEACHER_SOURCES);
    renderWithAppCache(<DocenteInicio />, { route: '/docente/inicio' });
    const link = await screen.findByRole('link', { name: /Gestión Cultural/ });
    expect(link).toHaveAttribute('href', '/docente/tomar-asistencia');
    expect(link).toHaveTextContent('18:00 · DM01');
  });

  it('keeps the three cards marked as up to date when nothing is pending', async () => {
    serve(TEACHER_SOURCES, { empty: true });
    renderWithAppCache(<DocenteInicio />, { route: '/docente/inicio' });
    const attendance = await readyCard('Asistencia de hoy');
    expect(within(attendance).getByText('0')).toBeInTheDocument();
    expect(within(attendance).getByText('Al día')).toBeInTheDocument();
    expect(within(await readyCard('Notas sin publicar')).getByText('Al día')).toBeInTheDocument();
    expect(screen.queryByRole('region', { name: 'Alumnos en riesgo' })).not.toBeInTheDocument();
  });

  it('shows an error with retry on the failed card without affecting the other cards', async () => {
    serve(TEACHER_SOURCES, { failing: ['/me/section-evaluation-configs'] });
    renderWithAppCache(<DocenteInicio />, { route: '/docente/inicio' });
    const alert = await screen.findByRole('alert');
    expect(within(alert.closest('article')).getByRole('button', { name: /Reintentar/ })).toBeInTheDocument();
    expect(within(await readyCard('Notas sin publicar')).getByText('1')).toBeInTheDocument();
  });
});
