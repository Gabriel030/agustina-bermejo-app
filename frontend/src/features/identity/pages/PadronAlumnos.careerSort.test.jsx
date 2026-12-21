import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PadronAlumnos } from './PadronAlumnos';

const authMock = vi.hoisted(() => ({ roles: ['ADMINISTRATIVO'] }));
vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { roles: authMock.roles } }),
}));

const API = 'http://localhost:8080';

beforeEach(() => {
  server.use(http.get(`${API}/prospects`, () => HttpResponse.json({ items: [], page: 0, size: 10, totalElements: 0 })));
});


function student(overrides = {}) {
  return {
    id: 1,
    personId: 11,
    nombre: 'Lucía',
    apellido: 'Acosta',
    dni: '32114508',
    username: 'lacosta',
    email: 'lucia@demo.test',
    onboardingStatus: 'CONFIRMADO',
    status: 'ACTIVE',
    emailVerified: true,
    attendanceRisk: 'NONE',
    missingRequiredDocuments: [],
    cohortCodes: [],
    legajo: '10007',
    careerNames: ['Tecnicatura en Enfermería'],
    ...overrides,
  };
}

function mockStudents(items, requests = []) {
  server.use(
    http.get(`${API}/students/career-names`, () => HttpResponse.json(['Tecnicatura en Enfermería', 'Tecnicatura en Seguridad'])),
    http.get(`${API}/students`, ({ request }) => {
      const params = new URL(request.url).searchParams;
      if (params.get('size') === '10') requests.push(params);
      return HttpResponse.json({ items, page: 0, size: 10, totalElements: items.length });
    }),
  );
  return requests;
}

describe('PadronAlumnos legajo, carrera y orden', () => {
  it('shows the legajo and the career of each student', async () => {
    mockStudents([student(), student({ id: 2, nombre: 'Mateo', apellido: 'Benítez', email: 'mateo@demo.test', legajo: undefined, careerNames: [] })]);
    renderWithProviders(<PadronAlumnos />);

    const lucia = (await screen.findByText('Acosta, Lucía')).closest('tr');
    const mateo = (await screen.findByText('Benítez, Mateo')).closest('tr');

    expect(within(lucia).getByText('#10007')).toBeInTheDocument();
    expect(within(lucia).getByText('Tecnicatura en Enfermería')).toBeInTheDocument();
    expect(within(mateo).getAllByText('—')).toHaveLength(2);
  });

  it('asks the server for the chosen career and resets the page', async () => {
    const requests = mockStudents([student()]);
    const user = userEvent.setup();
    renderWithProviders(<PadronAlumnos />);
    await screen.findByText('Acosta, Lucía');

    await user.click(await screen.findByRole('button', { name: 'Filtrar por carrera' }));
    await user.click(await screen.findByRole('checkbox', { name: 'Tecnicatura en Seguridad' }));

    await vi.waitFor(() => expect(requests.at(-1).get('career')).toBe('Tecnicatura en Seguridad'));
    expect(requests.at(-1).get('page')).toBe('0');
  });

  it('asks the server to sort by legajo ascending, then descending', async () => {
    const requests = mockStudents([student()]);
    const user = userEvent.setup();
    renderWithProviders(<PadronAlumnos />);
    await screen.findByText('Acosta, Lucía');

    await user.click(screen.getByRole('button', { name: /Legajo/ }));
    await vi.waitFor(() => expect(requests.at(-1).get('sort')).toBe('legajo,asc'));

    await user.click(screen.getByRole('button', { name: /Legajo/ }));
    await vi.waitFor(() => expect(requests.at(-1).get('sort')).toBe('legajo,desc'));
  });

  it('asks the server to sort by the lastname of the student', async () => {
    const requests = mockStudents([student()]);
    const user = userEvent.setup();
    renderWithProviders(<PadronAlumnos />);
    await screen.findByText('Acosta, Lucía');

    await user.click(screen.getByRole('button', { name: /Alumno/ }));

    await vi.waitFor(() => expect(requests.at(-1).get('sort')).toBe('lastname,asc'));
  });
});
