import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { AUDIT_ACTION_CODES, auditEntityLabel } from '@/features/audit/lib/auditLabels';
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { AuditLogPage } from './AuditLogPage';

const AUDIT_URL = 'http://localhost:8080/audit-log';

function event(id, overrides = {}) {
  return {
    id,
    action: 'STUDENT_WITHDRAWN',
    actorPersonId: 7,
    actorName: 'Marcela Quiroga',
    actorRole: 'DIRECTOR',
    entityType: 'STUDENT',
    entityId: 1307,
    beforeValue: '{"status":"ACTIVE"}',
    afterValue: '{"status":"WITHDRAWN"}',
    reason: 'Baja voluntaria',
    occurredAt: '2026-11-17T15:42:00',
    ...overrides,
  };
}

function pageOf(items, { number = 0, totalPages = 1 } = {}) {
  return { items, page: number, size: 10, totalElements: totalPages > 1 ? 10 * (totalPages - 1) + items.length : items.length };
}

function renderPage() {
  return renderWithProviders(<AuditLogPage endpoint="/audit-log" deniedAudience="Dirección" />);
}

describe('AuditLogPage', () => {
  it('shows page ordered by date and paginates', async () => {
    const pages = [];
    server.use(
      http.get(AUDIT_URL, ({ request }) => {
        const page = Number(new URL(request.url).searchParams.get('page'));
        pages.push(page);
        return HttpResponse.json(
          page === 0
            ? pageOf([event(2, { reason: 'Reciente', occurredAt: '2026-11-17T15:42:00' }), event(1, { reason: 'Antiguo', occurredAt: '2026-11-16T09:00:00' })], { totalPages: 2 })
            : pageOf([event(0, { reason: 'Segunda página' })], { number: 1, totalPages: 2 }),
        );
      }),
    );
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Reciente');
    const rows = screen.getAllByRole('row');
    expect(within(rows[1]).getByText('Reciente')).toBeInTheDocument();
    expect(within(rows[2]).getByText('Antiguo')).toBeInTheDocument();
    expect(screen.getAllByText('Marcela Quiroga').length).toBeGreaterThan(0);
    await user.click(screen.getByRole('button', { name: /Siguiente/ }));
    expect(await screen.findByText('Segunda página')).toBeInTheDocument();
    expect(pages).toEqual([0, 1]);
  });

  it('action filter sends the action param', async () => {
    const actions = [];
    server.use(
      http.get(AUDIT_URL, ({ request }) => {
        actions.push(new URL(request.url).searchParams.getAll('action'));
        return HttpResponse.json(pageOf([event(1)]));
      }),
    );
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Baja voluntaria');
    await user.click(screen.getByRole('button', { name: 'Filtrar por acción' }));
    await user.click(screen.getByRole('checkbox', { name: /Alta de personal/ }));
    await waitFor(() => expect(actions.at(-1)).not.toContain('STAFF_CREATED'));
    expect(actions.at(-1)).toContain('STUDENT_WITHDRAWN');
    expect(actions.at(-1).length).toBe(AUDIT_ACTION_CODES.length - 1);
  });

  it('sorting a column sends sort to the server and returns to the first page', async () => {
    const sorts = [];
    server.use(
      http.get(AUDIT_URL, ({ request }) => {
        sorts.push(new URL(request.url).searchParams.get('sort'));
        return HttpResponse.json(pageOf([event(1)]));
      }),
    );
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Baja voluntaria');
    expect(sorts.at(-1)).toBeNull();
    await user.click(screen.getByRole('button', { name: /Fecha/ }));
    await waitFor(() => expect(sorts.at(-1)).toBe('occurredAt,asc'));
    await user.click(screen.getByRole('button', { name: /Fecha/ }));
    await waitFor(() => expect(sorts.at(-1)).toBe('occurredAt,desc'));
  });

  async function openColumnSearch(user, title) {
    await user.click(screen.getByRole('button', { name: `Filtrar por ${title}` }));
    return screen.findByRole('searchbox', { name: `Buscar en ${title}` });
  }

  function recordParams() {
    const params = [];
    server.use(
      http.get(AUDIT_URL, ({ request }) => {
        params.push(Object.fromEntries(new URL(request.url).searchParams));
        return HttpResponse.json(pageOf([event(1)]));
      }),
    );
    return params;
  }

  it('actor column filter sends actorName once the text has two characters', async () => {
    const params = recordParams();
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Baja voluntaria');
    const field = await openColumnSearch(user, 'actor');
    await user.type(field, 'Ma');
    await waitFor(() => expect(params.at(-1)).toMatchObject({ actorName: 'Ma' }));
    expect(params.at(-1)).not.toHaveProperty('q');
  });

  it('actor column filter sends actorPersonId when the text is only digits', async () => {
    const params = recordParams();
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Baja voluntaria');
    const field = await openColumnSearch(user, 'actor');
    await user.type(field, '12');
    await waitFor(() => expect(params.at(-1)).toMatchObject({ actorPersonId: '12' }));
    expect(params.at(-1)).not.toHaveProperty('actorName');
  });

  it('clearing the actor column filter drops the actor filter from the query', async () => {
    const params = recordParams();
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Baja voluntaria');
    const field = await openColumnSearch(user, 'actor');
    await user.type(field, 'Ma');
    await waitFor(() => expect(params.at(-1)).toMatchObject({ actorName: 'Ma' }));
    await user.click(screen.getByRole('button', { name: /Limpiar todos/ }));
    await waitFor(() => expect(params.at(-1)).not.toHaveProperty('actorName'));
  });

  it('top search sends q once the text has two characters', async () => {
    const params = recordParams();
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Baja voluntaria');
    const search = screen.getByRole('searchbox', { name: 'Buscar en la auditoría' });
    expect(search).toHaveAttribute('placeholder', 'Buscar por actor, acción o motivo');
    await user.type(search, 'M');
    await user.type(search, 'a');
    await waitFor(() => expect(params.at(-1)).toMatchObject({ q: 'Ma' }));
    expect(params.map((entry) => entry.q)).not.toContain('M');
    expect(params.at(-1)).not.toHaveProperty('actorName');
  });

  it('clearing the top search drops q from the query', async () => {
    const params = recordParams();
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Baja voluntaria');
    const search = screen.getByRole('searchbox', { name: 'Buscar en la auditoría' });
    await user.type(search, 'baja');
    await waitFor(() => expect(params.at(-1)).toMatchObject({ q: 'baja' }));
    await user.clear(search);
    await waitFor(() => expect(params.at(-1)).not.toHaveProperty('q'));
  });

  it('reason column filter sends reason', async () => {
    const params = recordParams();
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Baja voluntaria');
    const field = await openColumnSearch(user, 'motivo');
    await user.type(field, 'baja');
    await waitFor(() => expect(params.at(-1)).toMatchObject({ reason: 'baja' }));
  });

  it('actor column shows the name and the id below it', async () => {
    server.use(http.get(AUDIT_URL, () => HttpResponse.json(pageOf([event(1)]))));
    renderPage();
    const row = (await screen.findByText('Baja voluntaria')).closest('tr');
    expect(within(row).getByText('Marcela Quiroga')).toBeInTheDocument();
    expect(within(row).getByText('#7')).toBeInTheDocument();
  });

  it('every role pill in the list is neutral and has no alert icon', async () => {
    const roles = ['DIRECTOR', 'PRECEPTOR', 'DOCENTE', 'PLATFORM_ADMIN'];
    server.use(http.get(AUDIT_URL, () => HttpResponse.json(pageOf(roles.map((actorRole, index) => event(index + 1, { actorRole, reason: `Motivo ${actorRole}` }))))));
    renderPage();
    for (const actorRole of roles) {
      const row = (await screen.findByText(`Motivo ${actorRole}`)).closest('tr');
      const pill = within(row).getByText(actorRole === 'PLATFORM_ADMIN' ? 'Plataforma' : actorRole === 'DIRECTOR' ? 'ADMIN' : actorRole[0] + actorRole.slice(1).toLowerCase());
      expect(pill).toHaveAttribute('data-tone', 'neutral');
      expect(pill.querySelector('svg')).toBeNull();
    }
  });

  it('the role pill in the detail is neutral and has no alert icon', async () => {
    server.use(http.get(AUDIT_URL, () => HttpResponse.json(pageOf([event(1, { actorRole: 'DOCENTE' })]))));
    const user = userEvent.setup();
    renderPage();
    await user.click(await screen.findByText('Baja voluntaria'));
    const dialog = await screen.findByRole('dialog');
    const pill = within(dialog).getByText('Docente');
    expect(pill).toHaveAttribute('data-tone', 'neutral');
    expect(pill.querySelector('svg')).toBeNull();
  });

  it('role filter narrows the list', async () => {
    server.use(
      http.get(AUDIT_URL, ({ request }) => {
        const roles = new URL(request.url).searchParams.getAll('actorRole');
        const all = [event(1, { actorRole: 'DIRECTOR', reason: 'Del ADMIN' }), event(2, { actorRole: 'DOCENTE', actorName: 'Rubén Ledesma', reason: 'Del docente' })];
        return HttpResponse.json(pageOf(roles.length ? all.filter((item) => roles.includes(item.actorRole)) : all));
      }),
    );
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Del docente');
    await user.click(screen.getByRole('button', { name: 'Filtrar por rol' }));
    await user.click(screen.getByRole('checkbox', { name: /Docente/ }));
    await waitFor(() => expect(screen.queryByText('Del docente')).not.toBeInTheDocument());
    expect(screen.getByText('Del ADMIN')).toBeInTheDocument();
  });

  it('unauthorized role is handled', async () => {
    server.use(http.get(AUDIT_URL, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderPage();
    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
    expect(screen.getByText(/solo para Dirección/)).toBeInTheDocument();
  });

  it('shows the empty state without filters and the no results state with filters', async () => {
    server.use(http.get(AUDIT_URL, () => HttpResponse.json(pageOf([]))));
    const user = userEvent.setup();
    renderPage();
    expect(await screen.findByText('Todavía no hay actividad registrada')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Filtros' }));
    await user.click(screen.getByRole('checkbox', { name: 'Seleccionar todo' }));
    await user.click(screen.getByRole('checkbox', { name: auditEntityLabel('STUDENT') }));
    expect(await screen.findByText('Ningún evento coincide')).toBeInTheDocument();
    await user.click(screen.getAllByRole('button', { name: /Limpiar (filtros|todos)/ })[0]);
    expect(await screen.findByText('Todavía no hay actividad registrada')).toBeInTheDocument();
  });

  it('shows a retry state on a server error', async () => {
    server.use(http.get(AUDIT_URL, () => HttpResponse.json(errorBody('INTERNAL_ERROR', { retryable: false }), { status: 500 })));
    renderPage();
    expect(await screen.findByText('No pudimos cargar la auditoría')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('shows loading skeletons while the request is pending', () => {
    server.use(http.get(AUDIT_URL, () => new Promise(() => {})));
    renderPage();
    expect(screen.getByLabelText('Cargando')).toBeInTheDocument();
  });

  it('rejects an inverted date range without sending it', async () => {
    const calls = [];
    server.use(
      http.get(AUDIT_URL, ({ request }) => {
        calls.push(new URL(request.url).searchParams.get('from'));
        return HttpResponse.json(pageOf([event(1)]));
      }),
    );
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Baja voluntaria');
    await user.click(screen.getByRole('button', { name: 'Filtros' }));
    await user.type(screen.getByLabelText('Fecha hasta'), '01/11/2026');
    await user.tab();
    await user.type(screen.getByLabelText('Fecha desde'), '10/11/2026');
    await user.tab();
    expect(await screen.findByRole('alert')).toHaveTextContent('no puede ser posterior');
    expect(calls.every((from) => from === null || from === '')).toBe(true);
  });

  it('date range from the calendar fields is sent to the server', async () => {
    const params = recordParams();
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Baja voluntaria');
    await user.click(screen.getByRole('button', { name: 'Filtros' }));
    await user.type(screen.getByLabelText('Fecha desde'), '01/11/2026');
    await user.tab();
    await waitFor(() => expect(params.at(-1)).toMatchObject({ from: '2026-11-01' }));
  });

  it('opens the detail with masked sensitive values', async () => {
    server.use(
      http.get(AUDIT_URL, () =>
        HttpResponse.json(pageOf([event(1, { action: 'PASSWORD_CHANGED', beforeValue: '{"passwordHash":"abc123"}', afterValue: 'texto { roto' })])),
      ),
    );
    const user = userEvent.setup();
    renderPage();
    await user.click(await screen.findByText('Baja voluntaria'));
    const dialog = await screen.findByRole('dialog');
    expect(within(dialog).getByText(/••••••••/, { selector: 'pre' })).toBeInTheDocument();
    expect(dialog).not.toHaveTextContent('abc123');
    expect(within(dialog).getByText('texto { roto')).toBeInTheDocument();
    expect(within(dialog).getByText(/no es JSON válido/)).toBeInTheDocument();
  });

  it('detail counts the changed fields and highlights the new value', async () => {
    server.use(
      http.get(AUDIT_URL, () =>
        HttpResponse.json(pageOf([event(1, { beforeValue: '{"status":"ACTIVE","section":"A"}', afterValue: '{"status":"WITHDRAWN","section":"A"}' })])),
      ),
    );
    const user = userEvent.setup();
    renderPage();
    await user.click(await screen.findByText('Baja voluntaria'));
    const dialog = await screen.findByRole('dialog');
    expect(within(dialog).getByText('1 campo cambió')).toBeInTheDocument();
    expect(within(dialog).getByText('WITHDRAWN')).toHaveAttribute('data-tone', 'warning');
    expect(within(dialog).getByText('ACTIVE')).toHaveAttribute('data-tone', 'neutral');
  });

  it('queries the platform endpoint when configured for it', async () => {
    let hit = false;
    server.use(
      http.get('http://localhost:8080/platform/audit-log', () => {
        hit = true;
        return HttpResponse.json(pageOf([event(1)]));
      }),
    );
    renderWithProviders(<AuditLogPage endpoint="/platform/audit-log" deniedAudience="el dueño de la plataforma" />);
    await screen.findByText('Baja voluntaria');
    expect(hit).toBe(true);
  });

  it('platform endpoint keeps the top search on the actor and never sends q or reason', async () => {
    const params = [];
    server.use(
      http.get('http://localhost:8080/platform/audit-log', ({ request }) => {
        params.push(Object.fromEntries(new URL(request.url).searchParams));
        return HttpResponse.json(pageOf([event(1)]));
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<AuditLogPage endpoint="/platform/audit-log" deniedAudience="el dueño de la plataforma" />);
    await screen.findByText('Baja voluntaria');
    const search = screen.getByRole('searchbox', { name: 'Buscar en la auditoría' });
    expect(search).toHaveAttribute('placeholder', 'Buscar por actor');
    await user.type(search, 'Ma');
    await waitFor(() => expect(params.at(-1)).toMatchObject({ actorName: 'Ma' }));
    expect(params.at(-1)).not.toHaveProperty('q');
    expect(screen.queryByRole('button', { name: 'Filtrar por motivo' })).not.toBeInTheDocument();
  });

  it('shows the subtitle and asks the server for ten events per page', async () => {
    const sizes = [];
    server.use(
      http.get(AUDIT_URL, ({ request }) => {
        sizes.push(new URL(request.url).searchParams.get('size'));
        return HttpResponse.json(pageOf([event(1)]));
      }),
    );
    renderPage();
    await screen.findByText('Baja voluntaria');
    expect(screen.getByText('Quién hizo qué y cuándo. El registro no se puede editar.')).toBeInTheDocument();
    expect(sizes[0]).toBe('10');
    expect(screen.getByText(/Mostrando 1/)).toBeInTheDocument();
  });

  it('shows consent reasons as readable text', async () => {
    server.use(http.get(AUDIT_URL, () => HttpResponse.json(pageOf([event(1, { reason: 'EMAIL/INSTITUTIONAL via PROFILE' })]))));
    renderPage();
    expect(await screen.findByText('Correo · avisos institucionales · desde el perfil')).toBeInTheDocument();
    expect(screen.queryByText('EMAIL/INSTITUTIONAL via PROFILE')).not.toBeInTheDocument();
  });

  it('entity and id filters live in the filters panel and are sent to the server', async () => {
    const params = [];
    server.use(
      http.get(AUDIT_URL, ({ request }) => {
        params.push(new URL(request.url).searchParams);
        return HttpResponse.json(pageOf([event(1)]));
      }),
    );
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Baja voluntaria');
    expect(screen.queryByLabelText('ID de entidad')).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Filtros' }));
    expect(screen.getByLabelText('ID de entidad')).toBeDisabled();
    await user.click(screen.getByRole('checkbox', { name: 'Seleccionar todo' }));
    await user.click(screen.getByRole('checkbox', { name: auditEntityLabel('STUDENT') }));
    await waitFor(() => expect(params.at(-1).getAll('entityType')).toEqual(['STUDENT']));
    await user.type(screen.getByLabelText('ID de entidad'), '1307');
    await waitFor(() => expect(params.at(-1).get('entityId')).toBe('1307'));
    expect(screen.getByRole('button', { name: 'Filtros, 1 activo' })).toBeInTheDocument();
  });

  it('several entity types are sent as repeated params and the entity id is dropped', async () => {
    const params = [];
    server.use(
      http.get(AUDIT_URL, ({ request }) => {
        params.push(new URL(request.url).searchParams);
        return HttpResponse.json(pageOf([event(1)]));
      }),
    );
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Baja voluntaria');
    await user.click(screen.getByRole('button', { name: 'Filtros' }));
    await user.click(screen.getByRole('checkbox', { name: 'Seleccionar todo' }));
    await user.click(screen.getByRole('checkbox', { name: auditEntityLabel('STUDENT') }));
    await user.type(screen.getByLabelText('ID de entidad'), '1307');
    await user.click(screen.getByRole('checkbox', { name: auditEntityLabel('INVOICE') }));
    await waitFor(() => expect(params.at(-1).getAll('entityType')).toEqual(['STUDENT', 'INVOICE']));
    expect(params.at(-1).has('entityId')).toBe(false);
    expect(screen.getByLabelText('ID de entidad')).toBeDisabled();
    expect(screen.getByLabelText('ID de entidad')).toHaveValue('');
  });
});
