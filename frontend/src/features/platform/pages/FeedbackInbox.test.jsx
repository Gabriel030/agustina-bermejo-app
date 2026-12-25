import { beforeEach, afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { resetCircuits, setRetrySleep } from '@/api/client';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import {
  FEEDBACK_ID,
  platformFeedbackCounts,
  platformFeedbackDetail,
  platformFeedbackItem,
  platformFeedbackPage,
} from '@/test/fixtures/platformFeedback';
import {
  platformFeedbackDetailHandler,
  platformFeedbackExportHandler,
  platformFeedbackListFailingHandler,
  platformFeedbackListForbiddenHandler,
  platformFeedbackListHandler,
  platformFeedbackStatusInvalidTransitionHandler,
} from '@/test/mocks/platformFeedbackHandlers';
import { FeedbackInbox } from './FeedbackInbox';

const API = 'http://localhost:8080';
const SECOND_ID = '1c9f6a52-5f0a-4b53-9a52-9a7d1d2f3c20';

const sampleItems = () => [
  platformFeedbackItem(),
  platformFeedbackItem({ id: SECOND_ID, title: 'La tabla no carga', status: 'SEEN', instituteId: 2, instituteName: 'Instituto Belgrano', environment: 'DEV', activeRole: 'DIRECTOR' }),
];

const samplePage = (overrides = {}) =>
  platformFeedbackPage(sampleItems(), { counts: platformFeedbackCounts({ NEW: 1, SEEN: 1, RESOLVED: 4 }), ...overrides });

function recordListRequests() {
  const requests = [];
  server.use(
    http.get(`${API}/platform/feedback`, ({ request }) => {
      requests.push(new URL(request.url).searchParams);
      return HttpResponse.json(samplePage());
    }),
  );
  return requests;
}

function renderPage() {
  return renderWithProviders(<FeedbackInbox />, { route: '/platform_admin/feedback' });
}

describe('FeedbackInbox', () => {
  beforeEach(() => {
    resetCircuits();
    setRetrySleep(async () => {});
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('listsWithServerFiltersAndCounts', async () => {
    const requests = recordListRequests();
    const user = userEvent.setup();
    renderPage();

    expect(await screen.findByText('No puedo cargar la nota')).toBeInTheDocument();
    expect(screen.getByText('La tabla no carga')).toBeInTheDocument();
    const statusGroup = screen.getByRole('group', { name: 'Estado' });
    expect(within(statusGroup).getByRole('button', { name: /^Todos\s*6$/ })).toHaveAttribute('aria-pressed', 'true');
    expect(within(statusGroup).getByRole('button', { name: /^Nuevo\s*1$/ })).toBeInTheDocument();
    expect(within(statusGroup).getByRole('button', { name: /^Resuelto\s*4$/ })).toBeInTheDocument();
    expect(requests.at(-1).get('status')).toBeNull();

    await user.click(within(statusGroup).getByRole('button', { name: /^Visto/ }));
    await waitFor(() => expect(requests.at(-1).get('status')).toBe('SEEN'));
    expect(requests.at(-1).get('page')).toBe('0');

    await user.type(screen.getByRole('searchbox', { name: 'Buscar en título y detalle' }), 'tabla');
    await waitFor(() => expect(requests.at(-1).get('q')).toBe('tabla'));

    await user.click(screen.getByRole('button', { name: 'Filtrar por instituto' }));
    await user.click(await screen.findByRole('checkbox', { name: /Instituto Belgrano/ }));
    await waitFor(() => expect(requests.at(-1).get('instituteId')).toBe('2'));
    expect(requests.at(-1).get('status')).toBe('SEEN');
    expect(requests.at(-1).get('q')).toBe('tabla');
  });

  it('opensDetailAndMarksSeen', async () => {
    let opened = false;
    let listRequests = 0;
    server.use(
      http.get(`${API}/platform/feedback`, () => {
        listRequests += 1;
        return HttpResponse.json(
          platformFeedbackPage(sampleItems(), { counts: platformFeedbackCounts({ NEW: opened ? 0 : 1, SEEN: opened ? 2 : 1 }) }),
        );
      }),
      http.get(`${API}/platform/feedback/:id`, () => {
        opened = true;
        return HttpResponse.json(platformFeedbackDetail());
      }),
    );
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByText('No puedo cargar la nota'));

    const detail = await screen.findByRole('dialog', { name: 'No puedo cargar la nota' });
    expect(within(detail).getByText('Marcela Quiroga')).toBeInTheDocument();
    expect(within(detail).getByText(/marcela@example.org/)).toBeInTheDocument();
    expect(within(detail).getByText('Notas de la comisión')).toBeInTheDocument();
    expect(within(detail).getByText('/docente/comisiones/:id/notas')).toBeInTheDocument();
    expect(within(detail).getByText('Visto')).toBeInTheDocument();
    expect(within(detail).getByText(/<b>No es negrita<\/b>/)).toBeInTheDocument();
    expect(detail.querySelector('b')).toBeNull();
    expect(within(detail).queryByRole('link')).toBeNull();
    expect(within(detail).getByText(/Falló el pedido/)).toBeInTheDocument();
    await waitFor(() => expect(listRequests).toBeGreaterThan(1));
    const statusGroup = screen.getByRole('group', { name: 'Estado', hidden: true });
    await waitFor(() => expect(within(statusGroup).getByRole('button', { name: /^Nuevo\s*0$/, hidden: true })).toBeInTheDocument());
  });

  it('showsAttachmentsFromTheAuthenticatedEndpointAndPendingOnes', async () => {
    const created = [];
    const revoked = [];
    URL.createObjectURL = vi.fn((blob) => {
      created.push(blob);
      return `blob:imagen-${created.length}`;
    });
    URL.revokeObjectURL = vi.fn((url) => revoked.push(url));
    server.use(platformFeedbackListHandler(samplePage()), platformFeedbackDetailHandler());
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByText('No puedo cargar la nota'));
    const detail = await screen.findByRole('dialog', { name: 'No puedo cargar la nota' });

    const image = await within(detail).findByRole('img', { name: 'Imagen adjunta 1' });
    expect(image).toHaveAttribute('src', 'blob:imagen-1');
    expect(within(detail).getByText('Imagen pendiente')).toBeInTheDocument();

    await user.click(within(detail).getByRole('button', { name: 'Ampliar imagen 1' }));
    expect(await screen.findByRole('dialog', { name: 'Imagen adjunta 1' })).toBeInTheDocument();

    await user.keyboard('{Escape}');
    await user.click(within(detail).getByRole('button', { name: 'Cerrar' }));
    await waitFor(() => expect(revoked).toContain('blob:imagen-1'));
  });

  it('copiesTheReporterEmail', async () => {
    server.use(platformFeedbackListHandler(samplePage()), platformFeedbackDetailHandler());
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByText('No puedo cargar la nota'));
    const detail = await screen.findByRole('dialog', { name: 'No puedo cargar la nota' });
    await user.click(within(detail).getByRole('button', { name: 'Copiar mail' }));

    expect(await navigator.clipboard.readText()).toBe('marcela@example.org');
    expect(await screen.findByText('Mail copiado')).toBeInTheDocument();
  });

  it('changesStatusAndNotes', async () => {
    const statusBodies = [];
    const noteBodies = [];
    let currentStatus = 'SEEN';
    server.use(
      platformFeedbackListHandler(samplePage()),
      http.get(`${API}/platform/feedback/:id`, () => HttpResponse.json(platformFeedbackDetail({ status: currentStatus }))),
      http.put(`${API}/platform/feedback/:id/status`, async ({ request }) => {
        const body = await request.json();
        statusBodies.push(body);
        currentStatus = body.status;
        return HttpResponse.json({ id: FEEDBACK_ID, status: body.status, statusChangedAt: '2026-12-22T09:00:00Z' });
      }),
      http.post(`${API}/platform/feedback/:id/notes`, async ({ request }) => {
        const body = await request.json();
        noteBodies.push(body);
        return HttpResponse.json({ id: '7d1d0a52-5f0a-4b53-9a52-9a7d1d2f3c12', body: body.body, authorName: 'Gabriel Antonietti', createdAt: '2026-12-22T10:00:00Z' }, { status: 201 });
      }),
    );
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByText('No puedo cargar la nota'));
    const detail = await screen.findByRole('dialog', { name: 'No puedo cargar la nota' });

    await user.click(await within(detail).findByRole('button', { name: 'Marcar como resuelto' }));
    expect(await within(detail).findByRole('button', { name: 'Reabrir' })).toBeInTheDocument();
    expect(statusBodies).toEqual([{ status: 'RESOLVED' }]);
    expect(within(detail).getByText('Resuelto')).toBeInTheDocument();

    await user.click(within(detail).getByRole('button', { name: 'Reabrir' }));
    expect(await within(detail).findByRole('button', { name: 'Marcar como resuelto' })).toBeInTheDocument();
    expect(statusBodies.at(-1)).toEqual({ status: 'SEEN' });
    await user.click(within(detail).getByRole('button', { name: 'Marcar como nuevo' }));
    await waitFor(() => expect(statusBodies.at(-1)).toEqual({ status: 'NEW' }));

    const addNote = within(detail).getByRole('button', { name: 'Agregar nota' });
    expect(addNote).toBeDisabled();
    await user.type(within(detail).getByLabelText('Nueva nota (no la ve el instituto)'), 'Le escribo mañana');
    await user.click(addNote);
    expect(await within(detail).findByText('Le escribo mañana')).toBeInTheDocument();
    expect(within(detail).getByText(/Gabriel Antonietti/)).toBeInTheDocument();
    expect(noteBodies).toEqual([{ body: 'Le escribo mañana' }]);
  });

  it('showsTheMessageWhenAStatusChangeIsRejected', async () => {
    server.use(platformFeedbackListHandler(samplePage()), platformFeedbackDetailHandler(), platformFeedbackStatusInvalidTransitionHandler);
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByText('No puedo cargar la nota'));
    const detail = await screen.findByRole('dialog', { name: 'No puedo cargar la nota' });
    await user.click(await within(detail).findByRole('button', { name: 'Marcar como resuelto' }));

    expect(await within(detail).findByRole('alert')).toHaveTextContent('Ese cambio de estado no está permitido para el feedback.');
  });

  it('exportsWithCurrentFilters', async () => {
    const exportRequests = [];
    const clicks = [];
    const listRequests = recordListRequests();
    URL.createObjectURL = vi.fn(() => 'blob:csv');
    URL.revokeObjectURL = vi.fn();
    vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(function recordClick() {
      clicks.push(this.download);
    });
    server.use(
      http.get(`${API}/platform/feedback/export`, ({ request }) => {
        exportRequests.push(new URL(request.url).searchParams);
        return new HttpResponse('﻿id\r\n', { headers: { 'Content-Type': 'text/csv', 'Content-Disposition': 'attachment; filename="feedback.csv"' } });
      }),
    );
    const user = userEvent.setup();
    renderPage();

    await screen.findByText('No puedo cargar la nota');
    await user.click(within(screen.getByRole('group', { name: 'Estado' })).getByRole('button', { name: /^Visto/ }));
    await user.type(screen.getByRole('searchbox', { name: 'Buscar en título y detalle' }), 'tabla');
    await waitFor(() => expect(listRequests.at(-1).get('q')).toBe('tabla'));
    await user.click(screen.getByRole('button', { name: 'Exportar CSV' }));

    await waitFor(() => expect(exportRequests).toHaveLength(1));
    const params = exportRequests[0];
    expect(params.get('status')).toBe('SEEN');
    expect(params.get('q')).toBe('tabla');
    expect(params.has('page')).toBe(false);
    expect(params.has('size')).toBe(false);
    expect(params.has('sort')).toBe(false);
    await waitFor(() => expect(clicks).toEqual(['feedback.csv']));
    expect(screen.queryByText(/se cortó/)).toBeNull();
  });

  it('warnsWhenTheExportWasTruncated', async () => {
    URL.createObjectURL = vi.fn(() => 'blob:csv');
    URL.revokeObjectURL = vi.fn();
    vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {});
    server.use(platformFeedbackListHandler(samplePage()), platformFeedbackExportHandler(true));
    const user = userEvent.setup();
    renderPage();

    await screen.findByText('No puedo cargar la nota');
    await user.click(screen.getByRole('button', { name: 'Exportar CSV' }));

    expect(await screen.findByText(/se cortó en las primeras 5\.000 filas/)).toBeInTheDocument();
  });

  describe('states', () => {
    it('rendersLoadingEmptyErrorAnd403States', async () => {
      server.use(platformFeedbackListFailingHandler);
      const failing = renderPage();
      expect(await screen.findByText('No pudimos cargar el feedback')).toBeInTheDocument();
      server.use(platformFeedbackListHandler(platformFeedbackPage([])));
      await userEvent.click(screen.getByRole('button', { name: 'Reintentar' }));
      expect(await screen.findByText('Todavía no llegó feedback')).toBeInTheDocument();
      failing.unmount();

      server.use(platformFeedbackListForbiddenHandler);
      renderPage();
      expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
    });

    it('showsLoadingSkeletonBeforeTheListArrives', async () => {
      server.use(http.get(`${API}/platform/feedback`, async () => new Promise(() => {})));
      renderPage();

      expect(await screen.findAllByLabelText('Cargando')).not.toHaveLength(0);
    });

    it('offersClearFiltersWhenAFilterLeavesNoResults', async () => {
      const user = userEvent.setup();
      server.use(
        http.get(`${API}/platform/feedback`, ({ request }) =>
          HttpResponse.json(new URL(request.url).searchParams.get('q') ? platformFeedbackPage([]) : samplePage()),
        ),
      );
      renderPage();

      await screen.findByText('No puedo cargar la nota');
      await user.type(screen.getByRole('searchbox', { name: 'Buscar en título y detalle' }), 'zzz');

      expect(await screen.findByText('Ningún feedback coincide')).toBeInTheDocument();
      await user.click(screen.getByRole('button', { name: 'Limpiar filtros' }));
      expect(await screen.findByText('No puedo cargar la nota')).toBeInTheDocument();
    });
  });
});
