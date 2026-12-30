import { afterEach, describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter, useLocation } from 'react-router-dom';
import { http, HttpResponse } from 'msw';
import { PeopleSearch } from '@/features/people-search';
import { server } from '@/test/mocks/server';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { id: 7, roles: ['ADMINISTRATIVO'] } }),
}));

const API = 'http://localhost:8080';
const EMPTY_GROUP = { items: [], total: 0 };

const LUCIA = {
  id: 11,
  firstName: 'Lucía',
  lastName: 'Ramírez',
  dni: '38112045',
  file: '20431',
  withdrawn: false,
  enrollments: [
    { kind: 'PROGRAM', name: 'Tec. en Administración', status: 'ENROLLED' },
    { kind: 'COURSE', name: 'Curso de Excel', status: 'ENROLLED' },
    { kind: 'COURSE', name: 'Curso de Word', status: 'REGULAR' },
  ],
};
const MARTIN = { id: 12, firstName: 'Martín', lastName: 'Ramírez', dni: '36904118', file: '17210', withdrawn: true, enrollments: [{ kind: 'PROGRAM', name: 'Tec. en Administración', status: 'WITHDRAWN' }] };
const JIMENA = { id: 13, firstName: 'Jimena', lastName: 'Paz', dni: '44287650', file: null, withdrawn: false, enrollments: [] };

function mockAccess(access) {
  server.use(http.get(`${API}/me/people-search-access`, () => HttpResponse.json(access)));
}

function mockSearch(body) {
  const requests = [];
  server.use(
    http.get(`${API}/people/search`, ({ request }) => {
      requests.push(new URL(request.url).searchParams.get('q'));
      return typeof body === 'function' ? body() : HttpResponse.json(body);
    }),
  );
  return requests;
}

function Where() {
  const location = useLocation();
  return <div data-testid="where">{`${location.pathname}${location.search}|${JSON.stringify(location.state)}`}</div>;
}

function setup() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  const user = userEvent.setup();
  render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={['/administrativo/inicio']}>
        <PeopleSearch />
        <Where />
      </MemoryRouter>
    </QueryClientProvider>,
  );
  return user;
}

async function openAndType(user, text) {
  await user.click(await screen.findAllByRole('button', { name: 'Buscar persona' }).then((buttons) => buttons[0]));
  const input = await screen.findByRole('combobox', { name: 'Buscar persona' });
  if (text) await user.type(input, text);
  return input;
}

afterEach(() => {
  vi.restoreAllMocks();
});

describe('PeopleSearch', () => {
  it('doesNotRenderTheBoxWithoutAnyReadPermission', async () => {
    mockAccess({ students: false, prospects: false, staff: false });
    setup();
    await waitFor(() => expect(screen.queryByRole('button', { name: 'Buscar persona' })).not.toBeInTheDocument());
  });

  it('showsTheHelpTextAndDoesNotQueryWithLessThanTwoCharacters', async () => {
    mockAccess({ students: true, prospects: false, staff: false });
    const requests = mockSearch({ students: EMPTY_GROUP });
    const user = setup();
    await openAndType(user, 'r');
    expect(screen.getByText('Nombre, apellido, DNI o legajo', { selector: 'div' })).toBeInTheDocument();
    await new Promise((resolve) => setTimeout(resolve, 400));
    expect(requests).toEqual([]);
  });

  it('listsResultsWithEnrollmentsBajaAndWithoutEnrollmentsAndOffersSeeAll', async () => {
    mockAccess({ students: true, prospects: false, staff: false });
    mockSearch({ students: { items: [LUCIA, MARTIN, JIMENA], total: 23 } });
    const user = setup();
    await openAndType(user, 'ramirez');
    expect(await screen.findByText('Ramírez, Lucía')).toBeInTheDocument();
    expect(screen.getByText('Legajo 20431 · DNI 38112045')).toBeInTheDocument();
    expect(screen.getByText('Tec. en Administración · Cursando')).toBeInTheDocument();
    expect(screen.getByText('Curso de Excel · Inscripto')).toBeInTheDocument();
    expect(screen.getByText('+1')).toBeInTheDocument();
    expect(screen.getByText('Baja')).toBeInTheDocument();
    expect(screen.queryByText(/motivo/i)).not.toBeInTheDocument();
    expect(screen.getByText('Sin inscripciones')).toBeInTheDocument();
    expect(screen.getByText('Ver los 23 alumnos')).toBeInTheDocument();
    expect(screen.getByRole('status', { name: '' })).toBeDefined();
  });

  it('showsTheEmptyMessageWhenNobodyMatches', async () => {
    mockAccess({ students: true, prospects: false, staff: false });
    mockSearch({ students: EMPTY_GROUP });
    const user = setup();
    await openAndType(user, 'zzzz');
    expect(await screen.findByText('No encontramos a nadie con ese dato')).toBeInTheDocument();
  });

  it('showsTheErrorWithRetryAndKeepsTheTypedText', async () => {
    mockAccess({ students: true, prospects: false, staff: false });
    let fail = true;
    mockSearch(() => (fail ? new HttpResponse(null, { status: 500 }) : HttpResponse.json({ students: { items: [JIMENA], total: 1 } })));
    const user = setup();
    const input = await openAndType(user, 'paz');
    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos completar la búsqueda');
    expect(input).toHaveValue('paz');
    fail = false;
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));
    expect(await screen.findByText('Paz, Jimena')).toBeInTheDocument();
  });

  it('groupsResultsByTypeOnlyForTheGroupsTheUserCanRead', async () => {
    mockAccess({ students: true, prospects: true, staff: false });
    mockSearch({
      students: { items: [JIMENA], total: 1 },
      prospects: { items: [{ id: 30, firstName: 'Joaquín', lastName: 'Paz', email: 'joaquin@correo.com' }], total: 1 },
    });
    const user = setup();
    await openAndType(user, 'paz');
    expect(await screen.findByText('Alumnos')).toBeInTheDocument();
    expect(screen.getByText('Postulantes')).toBeInTheDocument();
    expect(screen.queryByText('Personal')).not.toBeInTheDocument();
  });

  it('marksTheTwoRecordsOfAPersonWhoIsStudentAndStaff', async () => {
    mockAccess({ students: true, prospects: false, staff: true });
    mockSearch({
      students: { items: [{ ...JIMENA, firstName: 'Silvia', lastName: 'Doble' }], total: 1 },
      staff: { items: [{ id: 50, firstName: 'Silvia', lastName: 'Doble', roles: ['PRECEPTOR'] }], total: 1 },
    });
    const user = setup();
    await openAndType(user, 'doble');
    expect(await screen.findByText('Alumno')).toBeInTheDocument();
    expect(screen.getAllByText('Personal').length).toBeGreaterThanOrEqual(2);
    expect(screen.getByText('Preceptor')).toBeInTheDocument();
  });

  it('opensTheFichaByIdWithoutPuttingTheDniInTheUrl', async () => {
    mockAccess({ students: true, prospects: false, staff: true });
    mockSearch({
      students: { items: [LUCIA], total: 1 },
      staff: { items: [{ id: 50, firstName: 'Marta', lastName: 'Gómez', roles: ['DOCENTE'] }], total: 1 },
    });
    const user = setup();
    await openAndType(user, '38112045');
    await user.click(await screen.findByText('Ramírez, Lucía'));
    expect(screen.getByTestId('where')).toHaveTextContent('/administrativo/alumnos/11|null');
  });

  it('opensTheStaffFicha', async () => {
    mockAccess({ students: false, prospects: false, staff: true });
    mockSearch({ staff: { items: [{ id: 50, firstName: 'Marta', lastName: 'Gómez', roles: ['DOCENTE'] }], total: 1 } });
    const user = setup();
    await openAndType(user, 'gomez');
    await user.click(await screen.findByText('Gómez, Marta'));
    expect(screen.getByTestId('where')).toHaveTextContent('/administrativo/personal/50|null');
  });

  it('seeAllHandsTheTextToTheRosterThroughNavigationStateNotTheUrl', async () => {
    mockAccess({ students: true, prospects: false, staff: false });
    mockSearch({ students: { items: [LUCIA], total: 23 } });
    const user = setup();
    await openAndType(user, '38112045');
    await user.click(await screen.findByText('Ver los 23 alumnos'));
    expect(screen.getByTestId('where')).toHaveTextContent('/administrativo/alumnos|{"search":"38112045"}');
  });

  it('opensWithTheKeyboardShortcut', async () => {
    mockAccess({ students: true, prospects: false, staff: false });
    Object.defineProperty(HTMLElement.prototype, 'offsetParent', {
      configurable: true,
      get() {
        return document.body;
      },
    });
    try {
      const user = setup();
      await screen.findAllByRole('button', { name: 'Buscar persona' });
      await user.keyboard('{Control>}k{/Control}');
      expect(await screen.findByRole('combobox', { name: 'Buscar persona' })).toBeInTheDocument();
    } finally {
      delete HTMLElement.prototype.offsetParent;
    }
  });
});
