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
    ...overrides,
  };
}

function mockStudents(items, requests = []) {
  server.use(
    http.get(`${API}/students/cohort-codes`, () => HttpResponse.json(['2020-1C', '2022-2C'])),
    http.get(`${API}/students`, ({ request }) => {
      const params = new URL(request.url).searchParams;
      if (params.get('size') === '10') requests.push(params);
      return HttpResponse.json({ items, page: 0, size: 10, totalElements: items.length });
    }),
  );
  return requests;
}

describe('PadronAlumnos cohort', () => {
  it('shows the cohort codes of each student and Sin cohorte to an Administrativo', async () => {
    authMock.roles = ['ADMINISTRATIVO'];
    mockStudents([
      student({ cohortCodes: ['2020-1C'] }),
      student({ id: 2, nombre: 'Mateo', apellido: 'Benítez', email: 'mateo@demo.test', cohortCodes: ['2022-2C', '2024-1C'] }),
      student({ id: 3, nombre: 'Sofía', apellido: 'Cabrera', email: 'sofia@demo.test', cohortCodes: [] }),
    ]);
    renderWithProviders(<PadronAlumnos />);

    const lucia = (await screen.findByText('Acosta, Lucía')).closest('tr');
    expect(within(lucia).getByText('2020-1C')).toBeInTheDocument();
    const mateo = screen.getByText('Benítez, Mateo').closest('tr');
    expect(within(mateo).getByText('2022-2C, 2024-1C')).toBeInTheDocument();
    const sofia = screen.getByText('Cabrera, Sofía').closest('tr');
    expect(within(sofia).getByText('Sin cohorte')).toBeInTheDocument();
  });

  it('does not write Sin cohorte on the rows for a role that cannot complete it', async () => {
    authMock.roles = ['PRECEPTOR'];
    mockStudents([student({ cohortCodes: [] })]);
    renderWithProviders(<PadronAlumnos />);

    const row = (await screen.findByText('Acosta, Lucía')).closest('tr');
    expect(within(row).queryByText('Sin cohorte')).not.toBeInTheDocument();
  });

  it('asks the server for the chosen cohort and resets the page', async () => {
    authMock.roles = ['ADMINISTRATIVO'];
    const requests = mockStudents([student({ cohortCodes: ['2020-1C'] })]);
    const user = userEvent.setup();
    renderWithProviders(<PadronAlumnos />);
    await screen.findByText('Acosta, Lucía');

    await user.click(await screen.findByRole('button', { name: 'Filtrar por cohorte' }));
    await user.click(await screen.findByRole('checkbox', { name: '2020-1C' }));

    await vi.waitFor(() => expect(requests.at(-1).get('cohort')).toBe('2020-1C'));
    expect(requests.at(-1).get('withoutCohort')).toBeNull();
    expect(requests.at(-1).get('page')).toBe('0');
  });

  it('asks for the students without cohort with its own parameter', async () => {
    authMock.roles = ['ADMINISTRATIVO'];
    const requests = mockStudents([student()]);
    const user = userEvent.setup();
    renderWithProviders(<PadronAlumnos />);
    await screen.findByText('Acosta, Lucía');

    await user.click(await screen.findByRole('button', { name: 'Filtrar por cohorte' }));
    await user.click(await screen.findByRole('checkbox', { name: 'Sin cohorte' }));

    await vi.waitFor(() => expect(requests.at(-1).get('withoutCohort')).toBe('true'));
    expect(requests.at(-1).get('cohort')).toBeNull();
  });

  it('has no cohort filter in the prospects tab', async () => {
    authMock.roles = ['ADMINISTRATIVO'];
    mockStudents([]);
    server.use(http.get(`${API}/prospects`, () => HttpResponse.json({ items: [], page: 0, size: 25, totalElements: 0 })));
    const user = userEvent.setup();
    renderWithProviders(<PadronAlumnos />);

    await user.click(screen.getByRole('button', { name: /Prospectos/ }));

    expect(screen.queryByRole('button', { name: /Filtrar por/ })).not.toBeInTheDocument();
  });

  it('asks only for students with missing documents when the filter is pressed', async () => {
    authMock.roles = ['ADMINISTRATIVO'];
    const requests = mockStudents([student({ missingRequiredDocuments: ['DNI_FRENTE'] })]);
    const user = userEvent.setup();
    renderWithProviders(<PadronAlumnos />);
    await screen.findByText('Acosta, Lucía');

    await user.click(await screen.findByRole('button', { name: 'Filtrar por alertas' }));
    await user.click(await screen.findByRole('checkbox', { name: 'Documentación pendiente' }));

    await vi.waitFor(() => expect(requests.at(-1).get('missingDocuments')).toBe('true'));
    expect(requests.at(-1).get('page')).toBe('0');
  });

  it('starts filtered by missing documents when the link carries the parameter', async () => {
    authMock.roles = ['ADMINISTRATIVO'];
    const requests = mockStudents([student({ missingRequiredDocuments: ['DNI_FRENTE'] })]);
    renderWithProviders(<PadronAlumnos />, { route: '/administrativo/alumnos?documentacion=pendiente' });

    await screen.findByText('Acosta, Lucía');

    expect(requests.at(-1).get('missingDocuments')).toBe('true');
    expect(screen.getByRole('button', { name: 'Filtrar por alertas (filtro activo)' })).toBeInTheDocument();
  });
});
