import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithAppCache } from '@/test/renderWithAppCache';
import { errorBody } from '@/test/fixtures/errors';
import { contractList, contractObject } from '@/test/fixtures/fromContract';
import { DocenteInicio } from '@/features/workspace/pages/StaffHome';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: ['DOCENTE'] } }),
}));

const API = 'http://localhost:8080';
const at = (days) => new Date(Date.now() + days * 86400000).toISOString();
const dateIn = (days) => at(days).slice(0, 10);

const section = (id, overrides = {}) => ({ id, type: 'PROGRAM', subjectName: 'Gestión', sectionName: `Comisión ${id}`, termStartDate: at(-60), termEndDate: at(60), ...overrides });
const config = (id, overrides = {}) => ({ id, sectionKind: 'PROGRAM', subjectSectionId: id, courseSectionId: null, status: 'DRAFT', evaluationConfigDeadline: dateIn(-3), termEndDate: at(60), ...overrides });
const cell = (score, published, sequenceNumber = 1) => ({ gradeItemId: sequenceNumber, type: 'EXAM', sequenceNumber, version: 0, score, published, corrected: false });
const grid = (grades) => contractObject('/program-sections/{id}/grade-grid', {
  sectionId: 1,
  columns: [],
  students: [{ enrollmentId: 1, name: 'Alumno', lastname: 'Demo', dni: '1', condition: 'REGULAR', finalEnabled: false, pendingRequirements: [], grades }],
});

function serve({ configs = [config(11)], sections = [section(11)], grades = [cell(8, false)], boards = [], failing = [], forbidden = [] } = {}) {
  const respond = (path, build) => () => {
    if (forbidden.includes(path)) return HttpResponse.json(errorBody('ACCESS_DENIED'), { status: 403 });
    if (failing.includes(path)) return HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 });
    return HttpResponse.json(build());
  };
  server.use(
    http.get(`${API}/me/section-evaluation-configs`, respond('configs', () => contractList('/me/section-evaluation-configs', configs))),
    http.get(`${API}/me/teaching-sections`, respond('sections', () => contractList('/me/teaching-sections', sections))),
    http.get(`${API}/program-sections/:id/grade-grid`, respond('grids', () => grid(grades))),
    http.get(`${API}/exam-boards`, respond('boards', () => contractList('/exam-boards', boards))),
    http.get(`${API}/holidays`, () => HttpResponse.json(contractList('/holidays', []))),
    http.get(`${API}/terms`, () => HttpResponse.json(contractList('/terms', []))),
  );
}

async function readyCard(title) {
  return waitFor(() => {
    const element = screen.getByRole('article', { name: title });
    if (element.querySelector('[aria-busy]')) throw new Error('card still loading');
    return element;
  });
}

const render = () => renderWithAppCache(<DocenteInicio />, { route: '/docente/inicio' });

describe('DocenteInicio', () => {
  it('orders overdue configurations before unpublished grades and starts with the most urgent', async () => {
    serve();
    render();
    const grades = await readyCard('Notas sin publicar');
    const configs = await readyCard('Evaluaciones sin enviar');
    expect(within(configs).getByText('1')).toBeInTheDocument();
    expect(within(grades).getByRole('link', { name: 'Notas sin publicar' })).toHaveAttribute('href', '/docente/mis-comisiones/11');
    expect(configs.compareDocumentPosition(grades) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(screen.getByRole('link', { name: /Empezar por lo más urgente/ })).toHaveAttribute('href', '/docente/mis-comisiones/11');
  });

  it('puts unpublished grades first when no configuration is overdue', async () => {
    serve({ configs: [config(11, { evaluationConfigDeadline: dateIn(10) })] });
    render();
    const grades = await readyCard('Notas sin publicar');
    const configs = await readyCard('Evaluaciones sin enviar');
    expect(grades.compareDocumentPosition(configs) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(within(configs).getByText(/^Vence el /)).toBeInTheDocument();
  });

  it('ignores published grades, sent configurations and finished terms', async () => {
    serve({
      configs: [config(11, { status: 'APPROVED' }), config(12, { termEndDate: at(-1) })],
      grades: [cell(8, true)],
    });
    render();
    expect(await screen.findByRole('heading', { name: 'Todo al día' })).toBeInTheDocument();
    expect(screen.queryByRole('article', { name: 'Notas sin publicar' })).not.toBeInTheDocument();
    expect(screen.queryByText('Alumnos en riesgo')).not.toBeInTheDocument();
  });

  it('never shows a count while grade grids are loading', async () => {
    serve();
    server.use(http.get(`${API}/program-sections/:id/grade-grid`, () => new Promise(() => {})));
    render();
    await readyCard('Evaluaciones sin enviar');
    const grades = screen.getByRole('article', { name: 'Notas sin publicar' });
    expect(grades.querySelector('[aria-busy]')).not.toBeNull();
    expect(grades).not.toHaveTextContent('0');
  });

  it('keeps the other blocks usable when one source fails', async () => {
    serve({ failing: ['grids'] });
    render();
    await readyCard('Evaluaciones sin enviar');
    const grades = await readyCard('Notas sin publicar');
    expect(await within(grades).findByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('shows no access when every task is forbidden', async () => {
    serve({ forbidden: ['configs', 'sections'] });
    render();
    expect(await screen.findByText(/No tenés acceso/)).toBeInTheDocument();
    expect(screen.queryByRole('article')).not.toBeInTheDocument();
  });

  it('links upcoming exam boards to the teacher board list', async () => {
    serve({ boards: [{ id: 1, examDate: at(3), status: 'SCHEDULED', subjectName: 'Didáctica' }] });
    render();
    const events = await readyCard('Próximos eventos');
    expect(await within(events).findByRole('link', { name: /Didáctica/ })).toHaveAttribute('href', '/docente/mesas-de-examen');
  });
});
