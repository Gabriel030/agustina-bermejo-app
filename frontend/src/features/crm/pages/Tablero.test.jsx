import { describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { Tablero } from '@/features/crm/pages/Tablero';

vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: vi.fn(() => false) }));
vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { id: 7, nombre: 'Lucía', apellido: 'Paz' } }),
}));

const API = 'http://localhost:8080';

function prospectOf(id, stage, patch = {}) {
  return {
    id,
    personId: id + 100,
    nombre: `Nombre${id}`,
    apellido: `Apellido${id}`,
    email: `p${id}@example.com`,
    telefono: '1155550000',
    emailVerified: true,
    registeredAt: '2026-12-01T10:00:00Z',
    missingDocuments: [],
    stage,
    source: 'WEB',
    assignedPersonId: null,
    assignedPersonName: null,
    lossReason: null,
    followUpVersion: 0,
    lastContactAt: null,
    nextTaskDueDate: null,
    ...patch,
  };
}

function useBoard() {
  server.use(
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['enrollment.read_prospects', 'enrollment.manage_prospects'] })),
    http.get(`${API}/prospects/assignable-staff`, () => HttpResponse.json([])),
    http.get(`${API}/prospects/summary`, () =>
      HttpResponse.json({
        total: 1,
        unassigned: 0,
        notContactedOverThreeDays: 0,
        averageHoursToFirstContact: null,
        byStage: [{ stage: 'LOST', total: 9 }],
        bySource: [],
        byAssignee: [],
        lossReasons: [],
        registeredByMonth: [],
      }),
    ),
    http.get(`${API}/prospects`, ({ request }) => {
      const stage = new URL(request.url).searchParams.get('stages');
      if (stage === 'NEW') return HttpResponse.json({ items: [prospectOf(1, 'NEW', { assignedPersonName: 'Paz, Lucía' }), prospectOf(2, 'NEW')], page: 0, size: 5, totalElements: 33 });
      return HttpResponse.json({ items: [], page: 0, size: 5, totalElements: 0 });
    }),
    http.get(`${API}/prospects/:id/follow-up`, () =>
      HttpResponse.json({ studentId: 1, stage: 'NEW', source: 'WEB', lossReason: null, assignedPersonId: null, assignedPersonName: null, version: 0, updatedAt: '2026-12-01T10:00:00Z' }),
    ),
    http.get(`${API}/prospects/:id/contacts`, () => HttpResponse.json({ items: [], page: 0, size: 5, totalElements: 0 })),
    http.get(`${API}/prospects/:id/tasks`, () => HttpResponse.json({ items: [], page: 0, size: 5, totalElements: 0 })),
  );
}

describe('Tablero', () => {
  it('shows one column per stage with its count and the first cards', async () => {
    useBoard();
    renderWithProviders(<Tablero />, { route: '/director/crm/tablero' });

    const column = await screen.findByRole('region', { name: 'Nuevo' });
    expect(await within(column).findByText('Apellido1, Nombre1')).toBeInTheDocument();
    expect(within(column).getByText('33')).toBeInTheDocument();
    expect(within(column).getByText(/Paz, Lucía/)).toBeInTheDocument();
    expect(within(column).getByText(/sin responsable/)).toBeInTheDocument();
    expect(within(column).getAllByText('Sin contacto')).toHaveLength(2);
    const emptyColumn = screen.getByRole('region', { name: 'Reunión' });
    expect(await within(emptyColumn).findByText('0')).toBeInTheDocument();
    expect(within(emptyColumn).queryByText('Nadie en esta etapa.')).not.toBeInTheDocument();
  });

  it('shows the last contact date on the card', async () => {
    useBoard();
    server.use(
      http.get(`${API}/prospects`, ({ request }) => {
        const stage = new URL(request.url).searchParams.get('stages');
        const items = stage === 'NEW' ? [prospectOf(1, 'NEW', { lastContactAt: '2026-12-10T12:00:00Z' })] : [];
        return HttpResponse.json({ items, page: 0, size: 5, totalElements: items.length });
      }),
    );
    renderWithProviders(<Tablero />, { route: '/director/crm/tablero' });

    expect(await screen.findByText('Último contacto 10/12/2026')).toBeInTheDocument();
    expect(screen.getByText('Un vistazo a cada etapa. Tocá una tarjeta para abrir el detalle y cambiar la etapa; «Inscripto» se completa solo cuando se aprueba la solicitud.')).toBeInTheDocument();
  });

  it('links to the filtered list for the cards that do not fit in the column', async () => {
    useBoard();
    renderWithProviders(<Tablero />, { route: '/director/crm/tablero' });

    const more = await screen.findByRole('link', { name: 'Ver más (31)' });

    expect(more).toHaveAttribute('href', expect.stringContaining('/crm/interesados?f_stage=NEW'));
    expect(await screen.findByRole('link', { name: /Perdidos/ })).toHaveTextContent('9');
  });

  it('opens the detail panel when a card is chosen', async () => {
    useBoard();
    renderWithProviders(<Tablero />, { route: '/director/crm/tablero' });

    await userEvent.click(await screen.findByRole('button', { name: /Apellido1, Nombre1/ }));

    expect(await screen.findByRole('dialog')).toBeInTheDocument();
  });
});
