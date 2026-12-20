import { describe, expect, it, vi } from 'vitest';
import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { Cobranza } from '@/features/crm/pages/Cobranza';
import { todayIso } from '@/features/crm/lib/collectionCase';

vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));
vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { id: 7, nombre: 'Lucía', apellido: 'Paz' } }),
}));

const API = 'http://localhost:8080';

function isoDaysFromToday(offset) {
  const date = new Date();
  date.setDate(date.getDate() + offset);
  return todayIso(date);
}

const unassignedCase = {
  studentId: 21,
  studentName: 'Ana Gómez',
  dni: '40111222',
  oldestDaysOverdue: 75,
  overdueInstallments: 2,
  promiseState: 'BROKEN',
  assigneePersonId: null,
  assigneeName: null,
  lastContactDate: null,
  nextTaskDueDate: null,
  nextTaskDescription: null,
};

const assignedCase = {
  studentId: 22,
  studentName: 'Beto Ruiz',
  dni: '39888777',
  oldestDaysOverdue: 12,
  overdueInstallments: 1,
  promiseState: 'PENDING',
  assigneePersonId: 8,
  assigneeName: 'Ruiz, Marta',
  lastContactDate: isoDaysFromToday(-4),
  nextTaskDueDate: isoDaysFromToday(0),
  nextTaskDescription: 'Llamar',
};

const facets = {
  total: 2,
  promises: [
    { value: 'NONE', count: 0 },
    { value: 'PENDING', count: 1 },
    { value: 'BROKEN', count: 1 },
    { value: 'FULFILLED', count: 0 },
  ],
  assignees: [
    { personId: 8, name: 'Ruiz, Marta', count: 1 },
    { personId: null, name: 'Sin asignar', count: 1 },
  ],
  lastContact: [{ value: 'OVER_7_DAYS', count: 1 }],
  nextTask: [{ value: 'TODAY', count: 1 }],
};

const caseDetail = {
  studentId: 21,
  studentName: 'Ana Gómez',
  dni: '40111222',
  oldestDaysOverdue: 75,
  overdueInstallments: 2,
  inOverdueList: true,
  promiseState: 'BROKEN',
  assigneePersonId: null,
  assigneeName: null,
  version: 3,
};

const emptyPage = { items: [], page: 0, size: 5, totalElements: 0 };

function page(items, totalElements = items.length) {
  return { items, page: 0, size: 10, totalElements };
}

function permissionsFor(codes) {
  return http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: codes }));
}

const FULL_PERMISSIONS = [
  'billing.read_overdue_contacts',
  'crm.read_collection',
  'crm.manage_collection',
  'crm.reassign_collection',
];

function useHappyPath({ codes = FULL_PERMISSIONS, cases = [unassignedCase, assignedCase] } = {}) {
  server.use(
    permissionsFor(codes),
    http.get(`${API}/prospects/assignable-staff`, () =>
      HttpResponse.json([
        { id: 7, firstName: 'Lucía', lastName: 'Paz' },
        { id: 8, firstName: 'Marta', lastName: 'Ruiz' },
      ]),
    ),
    http.get(`${API}/collection-cases`, () => HttpResponse.json(page(cases))),
    http.get(`${API}/collection-cases/facets`, () => HttpResponse.json(facets)),
    http.get(`${API}/collection-cases/:studentId`, () => HttpResponse.json(caseDetail)),
    http.get(`${API}/collection-cases/:studentId/contacts`, () => HttpResponse.json(emptyPage)),
    http.get(`${API}/collection-cases/:studentId/tasks`, () => HttpResponse.json(emptyPage)),
  );
}

function renderPage(route = '/administrativo/crm/cobranza') {
  return renderWithProviders(<Cobranza />, { route });
}

async function openCase(name) {
  await userEvent.click(await screen.findByText(name));
  return screen.findByRole('dialog', { name });
}

describe('Cobranza', () => {
  it('lists each overdue student with days, promise state and assignee', async () => {
    useHappyPath();
    renderPage();

    await screen.findByText('Ana Gómez');
    const table = screen.getByRole('table');
    expect(within(table).getByText('Ana Gómez')).toBeInTheDocument();
    expect(within(table).getByText('75 días')).toBeInTheDocument();
    expect(within(table).getByText('Incumplida')).toBeInTheDocument();
    expect(within(table).getByText('Ruiz, Marta')).toBeInTheDocument();
    expect(within(table).getByText('Sin asignar')).toBeInTheDocument();
    expect(within(table).getByText('Hoy')).toBeInTheDocument();
  });

  it('asks the server for the most overdue first by default', async () => {
    const seen = [];
    useHappyPath();
    server.use(
      http.get(`${API}/collection-cases`, ({ request }) => {
        seen.push(new URL(request.url).searchParams);
        return HttpResponse.json(page([unassignedCase]));
      }),
    );
    renderPage();
    await screen.findByText('Ana Gómez');

    expect(seen[0].get('sort')).toBe('days,desc');
    expect(seen[0].get('size')).toBe('10');
  });

  it('shows the empty state when nobody has overdue installments', async () => {
    useHappyPath({ cases: [] });
    renderPage();

    expect(await screen.findByText('No hay alumnos con cuotas vencidas')).toBeInTheDocument();
  });

  it('shows the load error when the list fails', async () => {
    useHappyPath();
    server.use(http.get(`${API}/collection-cases`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderPage();

    expect(await screen.findByText('No pudimos cargar la cobranza')).toBeInTheDocument();
  });

  it('shows the no-access state when the list answers 403', async () => {
    useHappyPath();
    server.use(http.get(`${API}/collection-cases`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderPage();

    expect(await screen.findByText('No tenés acceso a la cobranza')).toBeInTheDocument();
  });

  it('shows the read-only notice and disables the actions without manage permission', async () => {
    useHappyPath({ codes: ['billing.read_overdue_contacts', 'crm.read_collection'] });
    renderPage();

    expect(await screen.findByText(/Tu rol puede ver la cobranza pero no registrar contactos ni promesas/)).toBeInTheDocument();
    const panel = await openCase('Ana Gómez');
    expect(within(panel).getByRole('button', { name: 'Registrar promesa de pago' })).toBeDisabled();
    expect(within(panel).getByRole('button', { name: 'Registrar contacto' })).toBeDisabled();
    expect(within(panel).getByRole('button', { name: 'Nueva tarea' })).toBeDisabled();
    expect(within(panel).queryByRole('button', { name: 'Tomar este caso' })).not.toBeInTheDocument();
    expect(within(panel).getByLabelText('Responsable')).toBeDisabled();
  });

  it('takes an unassigned case from the panel', async () => {
    const taken = vi.fn();
    useHappyPath();
    server.use(
      http.post(`${API}/collection-cases/21/take`, () => {
        taken();
        return HttpResponse.json({ ...caseDetail, assigneePersonId: 7, assigneeName: 'Paz, Lucía', version: 4 });
      }),
    );
    renderPage();

    const panel = await openCase('Ana Gómez');
    await userEvent.click(within(panel).getByRole('button', { name: 'Tomar este caso' }));

    await waitFor(() => expect(taken).toHaveBeenCalledTimes(1));
  });

  it('keeps the reassign select disabled without reassign permission', async () => {
    useHappyPath({ codes: ['billing.read_overdue_contacts', 'crm.read_collection', 'crm.manage_collection'] });
    renderPage();

    const panel = await openCase('Ana Gómez');
    expect(within(panel).getByLabelText('Responsable')).toBeDisabled();
    expect(within(panel).getByRole('button', { name: 'Tomar este caso' })).toBeEnabled();
  });

  it('shows the reload notice when the reassign hits a stale version', async () => {
    useHappyPath();
    server.use(
      http.put(`${API}/collection-cases/21/assignee`, () => HttpResponse.json(errorBody('COLLECTION_CASE_STALE'), { status: 409 })),
    );
    renderPage();

    const panel = await openCase('Ana Gómez');
    await userEvent.selectOptions(within(panel).getByLabelText('Responsable'), '8');

    expect(await within(panel).findByRole('button', { name: 'Recargar datos' })).toBeInTheDocument();
  });

  it('registers a payment promise with its date and amount', async () => {
    const bodies = [];
    useHappyPath();
    server.use(
      http.post(`${API}/collection-cases/21/contacts`, async ({ request }) => {
        bodies.push(await request.json());
        return HttpResponse.json({ id: 1, type: 'CALL', note: 'Acordó pagar', createdAt: '2027-03-25T10:00:00', authorName: null, promise: { id: 1, promisedDate: '2027-04-01', promisedAmount: null, status: 'PENDING', registeredAt: '2027-03-25T10:00:00', registeredByName: null } }, { status: 201 });
      }),
    );
    renderPage();

    const panel = await openCase('Ana Gómez');
    await userEvent.click(within(panel).getByRole('button', { name: 'Registrar promesa de pago' }));
    const dialog = await screen.findByRole('dialog', { name: 'Registrar promesa de pago' });
    expect(within(dialog).getByText('Ana Gómez se compromete a pagar. Si la fecha pasa sin pago, la promesa figura incumplida.')).toBeInTheDocument();
    await userEvent.type(within(dialog).getByLabelText('Qué se habló'), 'Acordó pagar la semana próxima');
    fireEvent.change(within(dialog).getByLabelText('Fecha prometida'), { target: { value: isoDaysFromToday(7) } });
    await userEvent.type(within(dialog).getByLabelText('Monto prometido (opcional)'), '48000,50');
    await userEvent.click(within(dialog).getByRole('button', { name: 'Guardar' }));

    await waitFor(() => expect(screen.queryByRole('dialog', { name: 'Registrar promesa de pago' })).not.toBeInTheDocument());
    expect(bodies).toEqual([
      {
        type: 'CALL',
        note: 'Acordó pagar la semana próxima',
        promise: { promisedDate: isoDaysFromToday(7), promisedAmount: { amount: '48000.50', currency: 'ARS' } },
      },
    ]);
  });

  it('blocks a promise dated before today', async () => {
    useHappyPath();
    renderPage();

    const panel = await openCase('Ana Gómez');
    await userEvent.click(within(panel).getByRole('button', { name: 'Registrar promesa de pago' }));
    const dialog = await screen.findByRole('dialog', { name: 'Registrar promesa de pago' });
    await userEvent.type(within(dialog).getByLabelText('Qué se habló'), 'Charla');
    fireEvent.change(within(dialog).getByLabelText('Fecha prometida'), { target: { value: isoDaysFromToday(-2) } });

    expect(within(dialog).getByText('La fecha prometida no puede ser anterior a hoy.')).toBeInTheDocument();
    expect(within(dialog).getByRole('button', { name: 'Guardar' })).toBeDisabled();
  });

  it('sends the promise column filter and the sort to the server with the contract parameters', async () => {
    const seen = [];
    useHappyPath();
    server.use(
      http.get(`${API}/collection-cases`, ({ request }) => {
        seen.push(new URL(request.url).searchParams);
        return HttpResponse.json(page([unassignedCase]));
      }),
    );
    renderPage();
    await screen.findByText('Ana Gómez');

    await userEvent.click(await screen.findByRole('button', { name: 'Filtrar por promesa de pago' }));
    await userEvent.click(await screen.findByRole('checkbox', { name: /Incumplida/ }));

    await waitFor(() => expect(seen.at(-1)?.getAll('promises')).toEqual(['NONE', 'PENDING', 'FULFILLED']));
    expect(seen.at(-1).get('sort')).toBe('days,desc');
  });

  it('sends the overdue days range to the server as daysFrom and daysTo', async () => {
    const seen = [];
    useHappyPath();
    server.use(
      http.get(`${API}/collection-cases`, ({ request }) => {
        seen.push(new URL(request.url).searchParams);
        return HttpResponse.json(page([unassignedCase]));
      }),
    );
    renderPage();
    await screen.findByText('Ana Gómez');

    await userEvent.click(await screen.findByRole('button', { name: 'Filtrar por días de mora' }));
    await userEvent.type(await screen.findByRole('spinbutton', { name: /desde/i }), '30');
    await userEvent.type(screen.getByRole('spinbutton', { name: /hasta/i }), '90');

    await waitFor(() => expect(seen.at(-1)?.get('daysTo')).toBe('90'));
    expect(seen.at(-1).get('daysFrom')).toBe('30');
  });
});
