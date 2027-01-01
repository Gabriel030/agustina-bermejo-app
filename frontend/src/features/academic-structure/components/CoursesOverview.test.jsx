import { describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { buildCourseRows } from '@/features/academic-structure/lib/courseListing';
import { buildStartMonths } from '@/features/academic-structure/lib/startCalendar';
import { CoursesOverview } from './CoursesOverview';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const API = 'http://localhost:8080';
const NOW = new Date(2027, 0, 1);

const cycle = (id, overrides = {}) => ({
  id,
  courseId: 5,
  programId: null,
  courseName: 'Curso X',
  status: 'APPROVED',
  startDate: '2027-06-07',
  endDate: '2027-11-30',
  sectionCodes: [`C-${id}`],
  preceptorNames: ['Persona Demo'],
  ...overrides,
});

const section = (enrolled, capacity, waitlisted = 0) => ({
  sectionId: enrolled,
  name: 'Comisión',
  kind: 'COURSE',
  enrolled,
  capacity,
  available: capacity - enrolled,
  waitlisted,
});

const COURSE = { id: 5, name: 'Curso X', status: 'ACTIVE', price: { amount: '100', currency: 'ARS' } };

function serve({ cycles, sections = [] }) {
  server.use(
    http.get(`${API}/courses`, () => HttpResponse.json([COURSE])),
    http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json(cycles)),
    http.get(`${API}/academic-offering-cycles/:id/occupancy`, ({ params }) =>
      HttpResponse.json({ cycleId: Number(params.id), sections }),
    ),
  );
}

describe('course listing rows', () => {
  it('flags each full section with a waitlist even when the course has free seats elsewhere', () => {
    const occupancies = new Map([[1, { sections: [section(10, 10, 4), section(0, 30)] }]]);
    const [row] = buildCourseRows({ courses: [COURSE], cycles: [cycle(1)], occupancies, checkPrices: true, now: NOW });
    expect(row.warnings.map((warning) => warning.kind)).toEqual(['FULL_WITH_WAITLIST']);
    expect(row.occupancy).toBe(25);
    expect(row.nextStart).toBe('2027-06-07');
  });

  it('flags a missing preceptor per cycle and a missing price only when prices are checked', () => {
    const cycles = [cycle(1, { preceptorNames: [] }), cycle(2, { preceptorNames: [] }), cycle(3, { status: 'DRAFT', preceptorNames: [] })];
    const input = { courses: [{ ...COURSE, price: null }], cycles, occupancies: new Map(), now: NOW };
    expect(buildCourseRows({ ...input, checkPrices: true })[0].warnings.map((warning) => warning.kind)).toEqual([
      'MISSING_PRICE',
      'MISSING_PRECEPTOR',
      'MISSING_PRECEPTOR',
    ]);
    expect(buildCourseRows({ ...input, checkPrices: false })[0].warnings).toHaveLength(2);
  });

  it('groups starts in three consecutive months across the year boundary', () => {
    const cycles = [cycle(1, { startDate: '2027-01-04' }), cycle(2, { startDate: '2026-12-01' })];
    const months = buildStartMonths({ cycles, offset: -1, now: NOW });
    expect(months.map((month) => [month.key, month.starts.length])).toEqual([
      ['2026-12', 1],
      ['2027-01', 1],
      ['2027-02', 0],
    ]);
  });
});

describe('CoursesOverview', () => {
  const detailPath = (id) => `/oferta-academica/cursos/${id}`;

  it('opens the warnings of a course with a link to the cycle that needs it', async () => {
    serve({ cycles: [cycle(1, { preceptorNames: [] })] });
    renderWithProviders(<CoursesOverview detailPath={detailPath} />, { route: '/director/oferta-academica' });
    await userEvent.click(await screen.findByRole('button', { name: '1 para decidir en Curso X' }));
    expect(screen.getByRole('link', { name: 'Asignar preceptor' }).getAttribute('href')).toContain('/oferta-academica/cursos/5?comision=1');
  });

  it('shows two starts per month and reveals the rest on demand', async () => {
    const month = new Date().toISOString().slice(0, 7);
    serve({ cycles: [1, 2, 3].map((id) => cycle(id, { startDate: `${month}-0${id}`, endDate: '2099-01-01' })) });
    renderWithProviders(<CoursesOverview detailPath={detailPath} />, { route: '/director/oferta-academica?vista=calendario' });
    const more = await screen.findByRole('button', { name: 'Ver 1 más' });
    expect(within(more.closest('[role="region"]')).getAllByRole('listitem')).toHaveLength(2);
    await userEvent.click(more);
    expect(screen.getAllByRole('listitem')).toHaveLength(3);
  });
});
