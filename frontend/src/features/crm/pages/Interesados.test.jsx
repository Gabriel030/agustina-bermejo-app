import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { contractList } from '@/test/fixtures/fromContract';
import { Interesados } from '@/features/crm/pages/Interesados';

vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));
vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { id: 7, nombre: 'Lucía', apellido: 'Paz' } }),
}));

const API = 'http://localhost:8080';

const prospect = {
  id: 11,
  personId: 111,
  nombre: 'Ana',
  apellido: 'Gómez',
  email: 'ana@example.com',
  telefono: '1155550000',
  emailVerified: true,
  registeredAt: '2026-12-01T10:00:00Z',
  missingDocuments: [],
  stage: 'NEW',
  source: 'WEB',
  assignedPersonId: null,
  assignedPersonName: null,
  lossReason: null,
  followUpVersion: 0,
  lastContactAt: null,
  nextTaskDueDate: null,
};

const facets = {
  total: 3,
  stage: [
    { value: 'NEW', count: 1 },
    { value: 'MEETING', count: 2 },
  ],
  source: [
    { value: 'WEB', count: 1 },
    { value: null, count: 2 },
  ],
  assignee: [
    { personId: 7, label: 'Paz, Lucía', count: 1 },
    { personId: null, label: null, count: 2 },
  ],
  assigneeTruncated: false,
  lastContact: [{ value: 'NEVER', count: 3 }],
  nextTask: [{ value: 'NONE', count: 3 }],
  documentation: [],
};

const followUp = { studentId: 11, stage: 'NEW', source: 'WEB', lossReason: null, assignedPersonId: null, assignedPersonName: null, version: 0, updatedAt: '2026-12-01T10:00:00Z' };
const emptyPage = { items: [], page: 0, size: 5, totalElements: 0 };

function page(items, totalElements = items.length) {
  return { items, page: 0, size: 20, totalElements };
}

function useHappyPath({ manage = true, list = [prospect] } = {}) {
  server.use(
    http.get(`${API}/me/permissions`, () =>
      HttpResponse.json({ permissionCodes: manage ? ['enrollment.read_prospects', 'enrollment.manage_prospects'] : ['enrollment.read_prospects'] }),
    ),
    http.get(`${API}/prospects/assignable-staff`, () =>
      HttpResponse.json([
        { id: 7, firstName: 'Lucía', lastName: 'Paz' },
        { id: 8, firstName: 'Marta', lastName: 'Ruiz' },
      ]),
    ),
    http.get(`${API}/prospects`, () => HttpResponse.json(page(list))),
    http.get(`${API}/prospects/facets`, () => HttpResponse.json(facets)),
    http.get(`${API}/prospects/:id/follow-up`, () => HttpResponse.json(followUp)),
    http.get(`${API}/prospects/:id/contacts`, () => HttpResponse.json(emptyPage)),
    http.get(`${API}/prospects/:id/tasks`, () => HttpResponse.json(emptyPage)),
  );
}

function renderPage(route = '/preceptor/crm/interesados') {
  return renderWithProviders(<Interesados />, { route });
}

describe('Interesados', () => {
  it('lists each prospect with stage, origin and assignee', async () => {
    useHappyPath();
    renderPage();

    expect(await screen.findByText('Gómez, Ana')).toBeInTheDocument();
    expect(within(screen.getByRole('table')).getByText('Nuevo')).toBeInTheDocument();
    expect(within(screen.getByRole('table')).getByText('Web')).toBeInTheDocument();
    expect(screen.getByText('Sin asignar')).toBeInTheDocument();
  });

  it('shows the create button with its icon, the short search and no search hint', async () => {
    useHappyPath();
    renderPage();

    expect(await screen.findByRole('link', { name: 'Nuevo interesado' })).toHaveAttribute('href', '/preceptor/alumnos/nuevo');
    expect(screen.getByPlaceholderText('Buscar por nombre o correo')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Cómo buscar y filtrar' })).not.toBeInTheDocument();
  });

  it('keeps Registrado out of the table and shows Documentación as a pill', async () => {
    useHappyPath({ list: [prospect, { ...prospect, id: 12, nombre: 'Beto', missingDocuments: ['DNI_FRENTE'] }] });
    renderPage();

    await screen.findByText('Gómez, Ana');
    const table = screen.getByRole('table');
    expect(within(table).queryByRole('columnheader', { name: /Registrado/ })).not.toBeInTheDocument();
    expect(within(table).getByText('Completa')).toBeInTheDocument();
    expect(within(table).getByText('Falta')).toBeInTheDocument();
  });

  it('sends the column filters, the sort and the search to the API', async () => {
    useHappyPath();
    const seen = [];
    server.use(
      http.get(`${API}/prospects`, ({ request }) => {
        seen.push(new URL(request.url).searchParams);
        return HttpResponse.json(page([prospect]));
      }),
    );
    renderPage();
    await screen.findByText('Gómez, Ana');

    await userEvent.click(await screen.findByRole('button', { name: 'Filtrar por etapa' }));
    await userEvent.click(await screen.findByRole('checkbox', { name: /Reunión/ }));
    await waitFor(() => expect(seen.at(-1).getAll('stages')).toEqual(['NEW']));
    expect(seen.at(-1).get('page')).toBe('0');

    await userEvent.keyboard('{Escape}');
    await userEvent.click(screen.getByRole('button', { name: /^Interesado/ }));
    await waitFor(() => expect(seen.at(-1).get('sort')).toBe('name,asc'));
    expect(seen.at(-1).getAll('stages')).toEqual(['NEW']);

    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar interesados' }), 'ana');
    await waitFor(() => expect(seen.at(-1).get('search')).toBe('ana'));
  });

  it('maps the empty values of origin and responsible to their own parameters', async () => {
    useHappyPath();
    const seen = [];
    server.use(
      http.get(`${API}/prospects`, ({ request }) => {
        seen.push(new URL(request.url).searchParams);
        return HttpResponse.json(page([prospect]));
      }),
    );
    renderPage();
    await screen.findByText('Gómez, Ana');

    await userEvent.click(await screen.findByRole('button', { name: 'Filtrar por origen' }));
    await userEvent.click(await screen.findByRole('checkbox', { name: /Web/ }));
    await waitFor(() => expect(seen.at(-1).get('withoutSource')).toBe('true'));
    expect(seen.at(-1).getAll('sources')).toEqual([]);
    await userEvent.keyboard('{Escape}');

    await userEvent.click(await screen.findByRole('button', { name: 'Filtrar por responsable' }));
    await userEvent.click(await screen.findByRole('checkbox', { name: /Sin asignar/ }));
    await waitFor(() => expect(seen.at(-1).getAll('assignedPersonIds')).toEqual(['7']));
    expect(seen.at(-1).get('unassigned')).toBeNull();
  });

  it('keeps the filters in the address so the list can be shared', async () => {
    useHappyPath();
    const seen = [];
    server.use(
      http.get(`${API}/prospects`, ({ request }) => {
        seen.push(new URL(request.url).searchParams);
        return HttpResponse.json(page([prospect]));
      }),
    );
    renderPage('/preceptor/crm/interesados?f_stage=MEETING,NEW&sort=registeredAt,desc&page=2');

    await screen.findByText('Gómez, Ana');

    expect(seen.at(-1).getAll('stages')).toEqual(['MEETING', 'NEW']);
    expect(seen.at(-1).get('sort')).toBe('registeredAt,desc');
    expect(seen.at(-1).get('page')).toBe('1');
    expect(await screen.findByText('1 filtro activo')).toBeInTheDocument();
  });

  it('shows the last contact as relative days and flags an overdue next task with text', async () => {
    const day = (offset) => {
      const date = new Date();
      date.setDate(date.getDate() + offset);
      return date.toLocaleDateString('en-CA');
    };
    useHappyPath({ list: [{ ...prospect, lastContactAt: `${day(-1)}T10:00:00`, nextTaskDueDate: day(-3) }] });
    renderPage();

    expect(await screen.findByText('Ayer')).toBeInTheDocument();
    expect(screen.getByText(/^Vencida · /)).toBeInTheDocument();
  });

  it('shows the empty state with a way to clear the filters', async () => {
    useHappyPath({ list: [] });
    renderPage('/preceptor/crm/interesados?f_stage=LOST');

    expect(await screen.findByText('Ningún interesado coincide')).toBeInTheDocument();
    await userEvent.click(screen.getAllByRole('button', { name: 'Limpiar todos los filtros' })[0]);
    expect(await screen.findByText('Todavía no hay interesados')).toBeInTheDocument();
  });

  it('shows an error state with retry when the list fails', async () => {
    useHappyPath();
    server.use(http.get(`${API}/prospects`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderPage();

    expect(await screen.findByText('No pudimos cargar los interesados')).toBeInTheDocument();
  });

  it('shows the no-access state when the API answers 403', async () => {
    useHappyPath();
    server.use(http.get(`${API}/prospects`, () => new HttpResponse(null, { status: 403 })));
    renderPage();

    expect(await screen.findByText('No tenés acceso al CRM')).toBeInTheDocument();
  });

  it('opens the panel with follow-up, contacts and tasks', async () => {
    useHappyPath();
    renderPage();

    await userEvent.click(await screen.findByText('Gómez, Ana'));

    const panel = await screen.findByRole('dialog');
    expect(await within(panel).findByLabelText('Etapa')).toHaveValue('NEW');
    expect(within(panel).getByText('Todavía no hay contactos registrados.')).toBeInTheDocument();
    await userEvent.click(within(panel).getByRole('tab', { name: 'Tareas' }));
    expect(await within(panel).findByText('No hay tareas para este interesado.')).toBeInTheDocument();
  });

  it('takes the prospect and shows the new responsible', async () => {
    useHappyPath();
    let claimBody = null;
    server.use(
      http.post(`${API}/prospects/11/follow-up/claim`, async ({ request }) => {
        claimBody = await request.json();
        return HttpResponse.json({ ...followUp, assignedPersonId: 7, assignedPersonName: 'Paz, Lucía', version: 1 });
      }),
    );
    renderPage();

    await userEvent.click(await screen.findByText('Gómez, Ana'));
    await userEvent.click(await screen.findByRole('button', { name: 'Tomar este interesado' }));

    await waitFor(() => expect(claimBody).toEqual({ version: 0 }));
    const panel = screen.getByRole('dialog');
    await waitFor(() => expect(within(panel).getByLabelText('Responsable', { selector: '#follow-up-assignee' })).toHaveValue('7'));
  });

  it('offers every assignable staff member returned by the server as responsible', async () => {
    useHappyPath();
    renderPage();

    await userEvent.click(await screen.findByText('Gómez, Ana'));
    const select = await screen.findByLabelText('Responsable', { selector: '#follow-up-assignee' });

    await waitFor(() => expect(within(select).getByRole('option', { name: 'Paz, Lucía' })).toBeInTheDocument());
    expect(within(select).getByRole('option', { name: 'Ruiz, Marta' })).toBeInTheDocument();
  });

  it('warns about a stale follow-up and blocks saving until reloaded', async () => {
    useHappyPath();
    server.use(
      http.put(`${API}/prospects/11/follow-up`, () =>
        HttpResponse.json(errorBody('PROSPECT_FOLLOW_UP_STALE'), { status: 409 }),
      ),
    );
    renderPage();

    await userEvent.click(await screen.findByText('Gómez, Ana'));
    await userEvent.selectOptions(await screen.findByLabelText('Etapa', { selector: '#follow-up-stage' }), 'MEETING');
    await userEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    expect(await screen.findByText('Otra persona modificó este interesado.')).toBeInTheDocument();
    expect(screen.getByText('Recargá para ver los cambios antes de guardar los tuyos.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar cambios' })).toBeDisabled();
    const panel = screen.getByRole('dialog');
    expect(within(panel).getByLabelText('Etapa', { selector: '#follow-up-stage' })).toBeDisabled();
    expect(within(panel).getByLabelText('Responsable', { selector: '#follow-up-assignee' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Recargar datos' })).toBeInTheDocument();
  });

  it('registers a contact from the dialog', async () => {
    useHappyPath();
    let body = null;
    server.use(
      http.post(`${API}/prospects/11/contacts`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ id: 1, type: 'CALL', note: body.note, authorPersonId: 7, authorName: 'Paz, Lucía', createdAt: '2026-12-12T10:00:00Z' }, { status: 201 });
      }),
    );
    renderPage();

    await userEvent.click(await screen.findByText('Gómez, Ana'));
    await userEvent.click(await screen.findByRole('button', { name: /Registrar contacto/ }));
    await userEvent.type(await screen.findByLabelText('Qué se habló'), 'Quiere visitar el instituto');
    await userEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() => expect(body).toEqual({ type: 'CALL', note: 'Quiere visitar el instituto' }));
  });

  it('creates a task from the dialog', async () => {
    useHappyPath();
    let body = null;
    server.use(
      http.post(`${API}/prospects/11/tasks`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ id: 1, studentId: 11, prospectName: 'Gómez, Ana', description: body.description, dueDate: body.dueDate, status: 'OPEN', overdue: false, assignedPersonId: 7, assignedPersonName: 'Paz, Lucía', completedAt: null, createdAt: '2026-12-12T10:00:00Z' }, { status: 201 });
      }),
    );
    renderPage();

    await userEvent.click(await screen.findByText('Gómez, Ana'));
    await userEvent.click(await screen.findByRole('button', { name: /Nueva tarea/ }));
    await userEvent.type(await screen.findByLabelText('Qué hay que hacer'), 'Llamar el lunes');
    await userEvent.type(screen.getByLabelText('Fecha'), '2026-12-21');
    await userEvent.selectOptions(screen.getByLabelText('Responsable', { selector: '#task-assignee' }), '7');
    await userEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() => expect(body).toEqual({ assignedPersonId: 7, description: 'Llamar el lunes', dueDate: '2026-12-21' }));
  });

  it('explains the read-only mode and disables every write action', async () => {
    useHappyPath({ manage: false });
    renderPage();

    await userEvent.click(await screen.findByText('Gómez, Ana'));

    expect(await screen.findByText('Tu rol puede ver este interesado pero no modificarlo. Para cambiarlo pedile acceso a un ADMIN.')).toBeInTheDocument();
    expect(screen.getByLabelText('Etapa', { selector: '#follow-up-stage' })).toBeDisabled();
    expect(screen.queryByRole('button', { name: 'Tomar este interesado' })).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Registrar contacto/ })).toBeDisabled();
    expect(screen.getByRole('button', { name: /Nueva tarea/ })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Guardar cambios' })).toBeDisabled();
  });

  it('labels contact notes without an author as coming from the system', async () => {
    useHappyPath();
    server.use(
      http.get(`${API}/prospects/:id/contacts`, () =>
        HttpResponse.json({
          items: [{ id: 3, type: 'NOTE', note: 'Solicitud enviada', authorPersonId: 1, authorName: null, createdAt: '2026-12-10T10:00:00Z' }],
          page: 0,
          size: 5,
          totalElements: 1,
        }),
      ),
    );
    renderPage();

    await userEvent.click(await screen.findByText('Gómez, Ana'));

    expect(await screen.findByText(/Sistema/)).toBeInTheDocument();
  });

  it('opens the panel of the prospect named in the link', async () => {
    useHappyPath();
    renderPage('/preceptor/crm/interesados?open=11&name=Gómez,%20Ana');

    expect(await screen.findByRole('heading', { name: 'Gómez, Ana' })).toBeInTheDocument();
    expect(await screen.findByLabelText('Etapa', { selector: '#follow-up-stage' })).toHaveValue('NEW');
  });

  it('marks the prospect as lost with a reason from the closed list', async () => {
    useHappyPath();
    let body = null;
    server.use(
      http.put(`${API}/prospects/11/follow-up`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ ...followUp, stage: 'LOST', lossReason: 'COST', version: 1 });
      }),
    );
    renderPage();

    await userEvent.click(await screen.findByText('Gómez, Ana'));
    await userEvent.click(await screen.findByRole('button', { name: 'Marcar como perdido' }));
    const dialog = await screen.findByRole('dialog', { name: 'Marcar como perdido' });
    expect(within(dialog).getByRole('button', { name: 'Marcar como perdido' })).toBeDisabled();
    await userEvent.selectOptions(within(dialog).getByLabelText('Motivo'), 'COST');
    await userEvent.click(within(dialog).getByRole('button', { name: 'Marcar como perdido' }));

    await waitFor(() => expect(body).toEqual({ stage: 'LOST', lossReason: 'COST', source: 'WEB', assignedPersonId: null, version: 0 }));
  });

  it('reopens a lost prospect in the stage chosen by the user', async () => {
    useHappyPath({ list: [{ ...prospect, stage: 'LOST', lossReason: 'COST' }] });
    server.use(http.get(`${API}/prospects/11/follow-up`, () => HttpResponse.json({ ...followUp, stage: 'LOST', lossReason: 'COST' })));
    let body = null;
    server.use(
      http.put(`${API}/prospects/11/follow-up`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ ...followUp, stage: 'MEETING', version: 1 });
      }),
    );
    renderPage();

    await userEvent.click(await screen.findByText('Gómez, Ana'));
    expect(await screen.findByText(/Marcado como perdido \(Costo\)/)).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Reabrir interesado' }));
    const dialog = await screen.findByRole('dialog', { name: 'Reabrir interesado' });
    await userEvent.selectOptions(within(dialog).getByLabelText('Etapa'), 'MEETING');
    await userEvent.click(within(dialog).getByRole('button', { name: 'Reabrir interesado' }));

    await waitFor(() => expect(body).toEqual({ stage: 'MEETING', lossReason: null, source: 'WEB', assignedPersonId: null, version: 0 }));
  });

  it('starts the admission application choosing a program and an open cohort', async () => {
    useHappyPath();
    let body = null;
    server.use(
      http.get(`${API}/programs`, () => HttpResponse.json(contractList('/programs', [{ id: 3, name: 'Tec. en Administración' }]))),
      http.get(`${API}/programs/3/cohorts`, () =>
        HttpResponse.json(contractList('/programs/{id}/cohorts', [{ id: 9, programId: 3, label: 'Cohorte 2027', admissionOpen: true }])),
      ),
      http.post(`${API}/prospects/11/applications`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({
          alreadyExisted: false,
          applicationId: 1,
          cohortId: 9,
          followUp: { ...followUp, stage: 'APPLICATION_SUBMITTED', version: 1 },
          programId: 3,
          programName: 'Tec. en Administración',
          status: 'PENDING',
        });
      }),
    );
    renderPage();

    await userEvent.click(await screen.findByText('Gómez, Ana'));
    await userEvent.click(await screen.findByRole('button', { name: 'Iniciar solicitud de ingreso' }));
    const dialog = await screen.findByRole('dialog', { name: 'Iniciar solicitud de ingreso' });
    await userEvent.selectOptions(await within(dialog).findByLabelText('Carrera'), '3');
    await userEvent.selectOptions(await within(dialog).findByLabelText('Cohorte'), '9');
    await userEvent.click(within(dialog).getByRole('button', { name: 'Iniciar solicitud' }));

    await waitFor(() => expect(body).toEqual({ programId: 3, cohortId: 9 }));
  });

  it('warns that an application is under review when the prospect already submitted one', async () => {
    useHappyPath({ list: [{ ...prospect, stage: 'APPLICATION_SUBMITTED' }] });
    server.use(http.get(`${API}/prospects/11/follow-up`, () => HttpResponse.json({ ...followUp, stage: 'APPLICATION_SUBMITTED' })));
    renderPage();

    await userEvent.click(await screen.findByText('Gómez, Ana'));

    expect(await screen.findByText(/Tiene una solicitud de ingreso en revisión/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Iniciar solicitud de ingreso' })).not.toBeInTheDocument();
  });
});
