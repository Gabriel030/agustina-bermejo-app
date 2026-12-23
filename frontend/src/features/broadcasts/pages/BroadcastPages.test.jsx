import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { BroadcastListPage } from './BroadcastListPage';
import { BroadcastDetailPage } from './BroadcastDetailPage';

const API = 'http://localhost:8080';

const SENDING_BROADCAST = {
  id: 7,
  name: 'Aviso de inicio de clases',
  category: 'INSTITUTIONAL',
  channel: 'EMAIL',
  status: 'SENDING',
  subject: 'Inicio de clases',
  bodyText: 'Las clases comienzan el lunes.',
  createdAt: '2026-11-17T10:00:00Z',
  confirmedAt: '2026-11-17T10:05:00Z',
  recipientCounts: { SENT: 120, QUEUED: 370, FAILED: 10, EXCLUDED: 3 },
};

function renderList(role = 'director') {
  return renderWithProviders(
    <Routes>
      <Route path={`/${role}/comunicaciones`} element={<BroadcastListPage />} />
      <Route path={`/${role}/comunicaciones/nuevo`} element={<h1>Asistente de envío</h1>} />
    </Routes>,
    { route: `/${role}/comunicaciones` },
  );
}

function renderDetail() {
  return renderWithProviders(
    <Routes>
      <Route path="/director/comunicaciones/:broadcastId" element={<BroadcastDetailPage />} />
    </Routes>,
    { route: '/director/comunicaciones/7' },
  );
}

function mockDetail(overrides = {}) {
  server.use(
    http.get(`${API}/broadcasts/7`, () => HttpResponse.json({ ...SENDING_BROADCAST, ...overrides })),
    http.get(`${API}/broadcasts/7/recipients`, () =>
      HttpResponse.json({
        items: [
          { personId: 10, fullName: 'Ana Pérez', status: 'SENT', addressMasked: 'a***@example.com' },
          { personId: 11, fullName: 'Luis Gómez', status: 'EXCLUDED', exclusionReason: 'OPTED_OUT' },
        ],
        page: 0,
        size: 50,
        totalElements: 2,
      }),
    ),
  );
}

describe('BroadcastListPage', () => {
  it('list shows status and confirmation date', async () => {
    renderList();
    expect(await screen.findByText('Aviso de inicio de clases')).toBeInTheDocument();
    const table = within(screen.getByRole('table'));
    expect(table.getByText('Confirmado')).toBeInTheDocument();
    expect(table.getByText('Correo')).toBeInTheDocument();
  });

  it('segmented control counts every status and filters the table', async () => {
    const broadcast = (id, name, status) => ({ id, name, status, channel: 'EMAIL', category: 'INSTITUTIONAL', createdAt: '2026-11-17T10:00:00Z', confirmedAt: '2026-11-17T10:05:00Z', confirmedByName: 'Laura Gómez', createdByName: 'Laura Gómez', recipientCounts: { SENT: 3, QUEUED: 1 } });
    server.use(
      http.get(`${API}/broadcasts`, () =>
        HttpResponse.json({
          items: [broadcast(1, 'Uno', 'DRAFT'), broadcast(2, 'Dos', 'CANCELLED'), broadcast(3, 'Tres', 'CANCELLED')],
          page: 0,
          size: 200,
          totalElements: 3,
        }),
      ),
    );
    renderList();
    await screen.findByText('Uno');
    const cancelled = screen.getByRole('button', { name: /Cancelado/ });
    expect(cancelled).toHaveTextContent('2');
    expect(screen.getByRole('button', { name: /Todos/ })).toHaveTextContent('3');
    await userEvent.click(cancelled);
    expect(screen.queryByText('Uno')).not.toBeInTheDocument();
    expect(screen.getByText('Dos')).toBeInTheDocument();
    expect(screen.getByText('Mostrando 1–2 de 2')).toBeInTheDocument();
  });

  it('shows the same columns as the director table', async () => {
    renderList();
    await screen.findByText('Aviso de inicio de clases');
    const headers = screen.getAllByRole('columnheader').map((header) => header.textContent.trim()).filter((name) => name && name !== 'Abrir');
    expect(headers).toEqual(['Envío', 'Canal', 'Destinatarios', 'Fecha', 'Estado']);
  });

  it('searches by subject and shows the recipients count', async () => {
    renderList();
    await screen.findByText('Aviso de inicio de clases');
    const row = screen.getByText('Aviso de inicio de clases').closest('tr');
    expect(within(row).getByText('1')).toBeInTheDocument();
    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar por asunto' }), 'zzz');
    expect(await screen.findByText('Ningún envío coincide')).toBeInTheDocument();
  });
});

describe('BroadcastListPage new broadcast button', () => {
  it.each(['director', 'administrativo', 'subdirector'])('%s reaches the wizard from the header button', async (role) => {
    renderList(role);
    await screen.findByText('Aviso de inicio de clases');
    await userEvent.click(screen.getByRole('link', { name: 'Nuevo envío' }));
    expect(await screen.findByRole('heading', { name: 'Asistente de envío' })).toBeInTheDocument();
  });

  it('shows a single button also inside the empty state', async () => {
    server.use(http.get(`${API}/broadcasts`, () => HttpResponse.json({ items: [], page: 0, size: 20, totalElements: 0 })));
    renderList();
    expect(await screen.findByText('Todavía no hay comunicaciones')).toBeInTheDocument();
    const links = screen.getAllByRole('link', { name: 'Nuevo envío' });
    expect(links).toHaveLength(1);
    expect(links[0]).toHaveAttribute('href', '/director/comunicaciones/nuevo');
  });

  it('keeps the search box and the page description visible with an empty list', async () => {
    server.use(http.get(`${API}/broadcasts`, () => HttpResponse.json({ items: [], page: 0, size: 20, totalElements: 0 })));
    renderList();
    expect(await screen.findByText('Todavía no hay comunicaciones')).toBeInTheDocument();
    expect(screen.getByRole('searchbox', { name: 'Buscar por asunto' })).toBeInTheDocument();
    expect(screen.getByText('Envíos masivos a alumnos y personal.')).toBeInTheDocument();
  });

  it('keeps the button while loading and after an error', async () => {
    server.use(http.get(`${API}/broadcasts`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderList();
    expect(screen.getByRole('link', { name: 'Nuevo envío' })).toBeInTheDocument();
    expect(await screen.findByText(/No pudimos cargar las comunicaciones/)).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Nuevo envío' })).toBeInTheDocument();
  });

  it('shows the no access notice without the button when the server answers 403', async () => {
    server.use(http.get(`${API}/broadcasts`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderList();
    expect(await screen.findByText('No tenés acceso a Comunicaciones')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Nuevo envío' })).not.toBeInTheDocument();
  });
});

describe('BroadcastDetailPage', () => {
  it('detail shows masked addresses and exclusion reasons', async () => {
    mockDetail();
    renderDetail();
    expect(await screen.findByText('a***@example.com')).toBeInTheDocument();
    expect(screen.getByText('Se dio de baja')).toBeInTheDocument();
    expect(screen.getByText('120 de 500 enviados')).toBeInTheDocument();
    expect(screen.getByText('Fallidos')).toBeInTheDocument();
  });

  it('cancel requires a reason of at least 10 characters', async () => {
    mockDetail();
    let cancelBody = null;
    server.use(
      http.post(`${API}/broadcasts/7/cancel`, async ({ request }) => {
        cancelBody = await request.json();
        return HttpResponse.json({ id: 7, status: 'CANCELLED' });
      }),
    );
    renderDetail();
    await userEvent.click(await screen.findByRole('button', { name: 'Cancelar envío' }));
    const confirm = screen.getAllByRole('button', { name: 'Cancelar envío' }).at(-1);
    expect(confirm).toBeDisabled();
    await userEvent.type(screen.getByPlaceholderText('Motivo de la cancelación'), 'corto');
    expect(confirm).toBeDisabled();
    await userEvent.type(screen.getByPlaceholderText('Motivo de la cancelación'), ' y suficiente');
    expect(confirm).toBeEnabled();
    await userEvent.click(confirm);
    await waitFor(() => expect(cancelBody).toEqual({ reason: 'corto y suficiente' }));
  });

  it('completed broadcasts cannot be cancelled', async () => {
    mockDetail({ status: 'COMPLETED' });
    renderDetail();
    await screen.findByText('Ana Pérez');
    expect(screen.queryByRole('button', { name: 'Cancelar envío' })).not.toBeInTheDocument();
  });
});
