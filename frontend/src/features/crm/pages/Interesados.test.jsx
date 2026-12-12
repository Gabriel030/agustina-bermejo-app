import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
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
  followUpVersion: 0,
};

const followUp = { studentId: 11, stage: 'NEW', source: 'WEB', assignedPersonId: null, assignedPersonName: null, version: 0, updatedAt: '2026-12-01T10:00:00Z' };
const emptyPage = { items: [], page: 0, size: 5, totalElements: 0 };

function page(items, totalElements = items.length) {
  return { items, page: 0, size: 20, totalElements };
}

function useHappyPath({ manage = true, list = [prospect] } = {}) {
  server.use(
    http.get(`${API}/me/permissions`, () =>
      HttpResponse.json({ permissionCodes: manage ? ['enrollment.read_prospects', 'enrollment.manage_prospects'] : ['enrollment.read_prospects'] }),
    ),
    http.get(`${API}/staff`, () =>
      HttpResponse.json([
        { id: 7, nombre: 'Lucía', apellido: 'Paz', role: 'PRECEPTOR', status: 'ACTIVE', email: 'l@x.com', dni: '1', telefono: null, username: 'lp' },
        { id: 8, nombre: 'Marta', apellido: 'Ruiz', role: 'DOCENTE', status: 'ACTIVE', email: 'm@x.com', dni: '2', telefono: null, username: 'mr' },
      ]),
    ),
    http.get(`${API}/prospects`, () => HttpResponse.json(page(list))),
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
    expect(within(screen.getByRole('table')).getByText('Sitio web')).toBeInTheDocument();
    expect(screen.getByText('Sin responsable')).toBeInTheDocument();
  });

  it('sends the filters chosen by the user to the API', async () => {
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

    await userEvent.selectOptions(screen.getByLabelText('Filtrar por etapa'), 'MEETING');
    await userEvent.selectOptions(screen.getByLabelText('Filtrar por origen'), 'REFERRAL');
    await userEvent.click(screen.getByRole('button', { name: 'Mis interesados' }));

    await waitFor(() => {
      const last = seen.at(-1);
      expect(last.get('stage')).toBe('MEETING');
      expect(last.get('source')).toBe('REFERRAL');
      expect(last.get('assignedPersonId')).toBe('7');
      expect(last.get('page')).toBe('0');
    });
  });

  it('shows the empty state with a way to clear the filters', async () => {
    useHappyPath({ list: [] });
    renderPage();

    expect(await screen.findByText('Todavía no hay interesados')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Mis interesados' }));
    expect(await screen.findByText('Ningún interesado coincide')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Quitar filtros' }));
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

    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
  });

  it('opens the panel with follow-up, contacts and tasks', async () => {
    useHappyPath();
    renderPage();

    await userEvent.click(await screen.findByText('Gómez, Ana'));

    const panel = await screen.findByRole('dialog');
    expect(await within(panel).findByLabelText('Etapa')).toHaveValue('NEW');
    expect(within(panel).getByText('Todavía no hay contactos registrados.')).toBeInTheDocument();
    expect(within(panel).getByText('No hay tareas para este interesado.')).toBeInTheDocument();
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
    await waitFor(() => expect(screen.getByLabelText('Responsable')).toHaveValue('7'));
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
    await userEvent.selectOptions(await screen.findByLabelText('Etapa'), 'MEETING');
    await userEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    expect(await screen.findByText(/Otra persona modificó el seguimiento/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Recargar' })).toBeInTheDocument();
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
    await userEvent.type(await screen.findByLabelText('Nota'), 'Quiere visitar el instituto');
    await userEvent.click(screen.getByRole('button', { name: 'Registrar' }));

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
    await userEvent.type(screen.getByLabelText('Fecha límite'), '2026-12-21');
    await userEvent.selectOptions(screen.getByLabelText('Responsable', { selector: '#task-assignee' }), '7');
    await userEvent.click(screen.getByRole('button', { name: 'Crear tarea' }));

    await waitFor(() => expect(body).toEqual({ assignedPersonId: 7, description: 'Llamar el lunes', dueDate: '2026-12-21' }));
  });

  it('hides every write action when the user can only read', async () => {
    useHappyPath({ manage: false });
    renderPage();

    await userEvent.click(await screen.findByText('Gómez, Ana'));

    expect(await screen.findByLabelText('Etapa')).toBeDisabled();
    expect(screen.queryByRole('button', { name: 'Guardar' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Tomar este interesado' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Registrar contacto/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Nueva tarea/ })).not.toBeInTheDocument();
  });
});
