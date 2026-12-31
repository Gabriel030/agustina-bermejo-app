import { afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { ClassBookPage } from '@/features/attendance/pages/ClassBookPage';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: { success: vi.fn(), error: vi.fn(), warning: vi.fn() } }));

const API = 'http://localhost:8080';

function entry(overrides) {
  return {
    classSessionId: 1,
    classDate: '2026-12-14',
    startTime: '19:00:00',
    endTime: '21:00:00',
    classroom: 'Aula 3',
    instructorName: 'Paula Ríos',
    status: 'COMPLETED',
    topic: 'Límites laterales',
    observations: '',
    withoutTopic: false,
    canceled: false,
    ...overrides,
  };
}

const items = [
  entry({ classSessionId: 1 }),
  entry({ classSessionId: 2, classDate: '2026-12-16', topic: '', withoutTopic: true }),
  entry({ classSessionId: 3, classDate: '2026-12-18', topic: '', withoutTopic: true, canceled: true, observations: 'Feriado puente.' }),
];

function stubBook(list = items) {
  server.use(http.get(`${API}/program-sections/:id/class-book`, () => HttpResponse.json({ items: list, totalElements: list.length, page: 0, size: 200 })));
}

function renderBook(role) {
  return renderWithProviders(
    <Routes>
      <Route path={`${role}/libro-de-temas/:sectionId`} element={<ClassBookPage />} />
    </Routes>,
    { route: `/${role}/libro-de-temas/5` },
  );
}

afterEach(() => vi.clearAllMocks());

describe('ClassBookPage', () => {
  it('shows the counters of the section in the segmented filter', async () => {
    stubBook([...items, entry({ classSessionId: 4, classDate: '2026-12-21' })]);
    renderBook('administrativo');
    const views = await screen.findByRole('group', { name: 'Ver clases' });
    expect(within(views).getByRole('button', { name: 'Todas 4' })).toHaveAttribute('aria-pressed', 'true');
    expect(within(views).getByRole('button', { name: 'Sin tema 1' })).toBeInTheDocument();
    expect(within(views).getByRole('button', { name: 'Canceladas 1' })).toBeInTheDocument();
  });

  it('filters the classes by view', async () => {
    stubBook();
    renderBook('preceptor');
    await screen.findByText('Límites laterales');
    await userEvent.click(screen.getByRole('button', { name: 'Canceladas 1' }));
    expect(screen.getByText('Feriado puente.')).toBeInTheDocument();
    expect(screen.queryByText('Límites laterales')).not.toBeInTheDocument();
  });

  it('searches the classes by topic and recounts the views', async () => {
    stubBook([...items, entry({ classSessionId: 4, classDate: '2026-12-21', topic: 'Derivadas parciales' })]);
    renderBook('preceptor');
    await screen.findByText('Límites laterales');
    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar por tema' }), 'limites');
    await waitFor(() => expect(screen.queryByText('Derivadas parciales')).not.toBeInTheDocument());
    expect(screen.getByText('Límites laterales')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Todas 1' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Sin tema 0' })).toBeInTheDocument();
  });

  it('keeps the spaces typed in the topic search', async () => {
    stubBook();
    renderBook('preceptor');
    await screen.findByText('Límites laterales');
    const search = screen.getByRole('searchbox', { name: 'Buscar por tema' });
    await userEvent.type(search, 'limites late');
    expect(search).toHaveValue('limites late');
    expect(screen.getByText('Límites laterales')).toBeInTheDocument();
  });

  it('clears the search from the filtered empty state', async () => {
    stubBook();
    renderBook('preceptor');
    await screen.findByText('Límites laterales');
    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar por tema' }), 'integrales');
    expect(await screen.findByText('Nada para mostrar con ese filtro')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Limpiar filtros' }));
    expect(await screen.findByText('Límites laterales')).toBeInTheDocument();
  });

  it('shows the empty state when the commission has no classes', async () => {
    stubBook([]);
    renderBook('director');
    expect(await screen.findByText('Todavía no hay clases registradas en esta comisión')).toBeInTheDocument();
    expect(screen.queryByRole('group', { name: 'Ver clases' })).not.toBeInTheDocument();
    expect(screen.queryByRole('searchbox', { name: 'Buscar por tema' })).not.toBeInTheDocument();
  });

  it('offers the download only to staff roles', async () => {
    stubBook();
    const { unmount } = renderBook('preceptor');
    await waitFor(() => expect(screen.getByRole('button', { name: 'Descargar' })).toBeEnabled());
    unmount();
    renderBook('docente');
    await screen.findByText('Límites laterales');
    expect(screen.queryByRole('button', { name: 'Descargar' })).not.toBeInTheDocument();
  });

  it('lets the teacher load the topic of a class without one', async () => {
    stubBook();
    let body = null;
    server.use(
      http.patch(`${API}/program-sections/5/class-sessions/2026-12-16`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ topic: 'Derivada', observations: '', status: 'COMPLETED' });
      }),
    );
    renderBook('docente');
    await userEvent.click(await screen.findByRole('button', { name: /Abrir clase del mié 16\/12/ }));
    const save = screen.getByRole('button', { name: 'Guardar cambios' });
    expect(save).toBeDisabled();
    await userEvent.type(screen.getByLabelText('Tema dictado'), 'Derivada');
    await userEvent.click(save);
    await waitFor(() => expect(body).toEqual({ topic: 'Derivada', observations: '' }));
    expect(toast.success).toHaveBeenCalledWith('Tema guardado');
  });

it('lets the teacher correct a loaded topic with a reason', async () => {
  stubBook();
  let body = null;
  server.use(
    http.patch(`${API}/program-sections/5/class-sessions/2026-12-14`, async ({ request }) => {
      body = await request.json();
      return HttpResponse.json({ topic: 'Límites laterales y continuidad', observations: '', status: 'COMPLETED' });
    }),
  );
  renderBook('docente');
  await userEvent.click(await screen.findByRole('button', { name: /Abrir clase del lun 14\/12/ }));
  await userEvent.type(screen.getByLabelText('Tema dictado'), ' y continuidad');
  await userEvent.type(screen.getByLabelText('Motivo de la corrección'), 'El tema cargado estaba incompleto');
  expect(screen.getByText('33 / 500')).toBeInTheDocument();
  expect(screen.getByLabelText('Motivo de la corrección')).toHaveAttribute('placeholder', 'Contá qué cambia y por qué (mínimo 10 caracteres)');
  await userEvent.click(screen.getByRole('button', { name: 'Guardar corrección' }));
  await waitFor(() =>
    expect(body).toEqual({ topic: 'Límites laterales y continuidad', observations: '', reason: 'El tema cargado estaba incompleto' }),
  );
  expect(toast.success).toHaveBeenCalledWith('Tema guardado', { description: 'La corrección quedó registrada con tu nombre y el motivo.' });
});

it('blocks the correction while the reason is shorter than ten characters', async () => {
  stubBook();
  const patch = vi.fn();
  server.use(
    http.patch(`${API}/program-sections/5/class-sessions/2026-12-14`, () => {
      patch();
      return HttpResponse.json({ topic: 'x', observations: '', status: 'COMPLETED' });
    }),
  );
  renderBook('docente');
  await userEvent.click(await screen.findByRole('button', { name: /Abrir clase del lun 14\/12/ }));
  await userEvent.type(screen.getByLabelText('Tema dictado'), ' y continuidad');
  await userEvent.type(screen.getByLabelText('Motivo de la corrección'), 'Error');
  await userEvent.click(screen.getByRole('button', { name: 'Guardar corrección' }));
  expect(screen.getByText('El motivo debe tener al menos 10 caracteres.')).toBeInTheDocument();
  expect(screen.getByLabelText('Motivo de la corrección')).toHaveAttribute('aria-invalid', 'true');
  expect(patch).not.toHaveBeenCalled();
});

it('shows the reason rejected by the server on the field and in an alert inside the sheet', async () => {
  stubBook();
  server.use(
    http.patch(`${API}/program-sections/5/class-sessions/2026-12-14`, () =>
      HttpResponse.json(errorBody('CLASS_SESSION_CORRECTION_REASON_INVALID'), { status: 400 }),
    ),
  );
  renderBook('docente');
  await userEvent.click(await screen.findByRole('button', { name: /Abrir clase del lun 14\/12/ }));
  await userEvent.type(screen.getByLabelText('Tema dictado'), ' y continuidad');
  await userEvent.type(screen.getByLabelText('Motivo de la corrección'), 'El tema cargado estaba incompleto');
  await userEvent.click(screen.getByRole('button', { name: 'Guardar corrección' }));
  const message = 'El motivo de la corrección debe tener entre 10 y 500 caracteres.';
  const alert = await screen.findByRole('alert');
  expect(alert).toHaveTextContent('No pudimos guardar los cambios');
  expect(alert).toHaveTextContent(`Tu texto se conserva. ${message}`);
  expect(screen.getByText(message, { selector: '#class-book-reason-error' })).toBeInTheDocument();
  expect(screen.getByLabelText('Motivo de la corrección')).toHaveValue('El tema cargado estaba incompleto');
  expect(toast.error).not.toHaveBeenCalled();
});

it('shows the correction history of the class', async () => {
  stubBook();
  renderBook('preceptor');
  await userEvent.click(await screen.findByRole('button', { name: /Abrir clase del lun 14\/12/ }));
  const history = await screen.findByRole('list', { name: 'Correcciones' });
  expect(history).toHaveTextContent('03/03/2026 10:15 · Laura Gómez');
  expect(history).toHaveTextContent('Antes: «Límites»');
  expect(history).toHaveTextContent('Motivo: «El tema cargado estaba incompleto»');
});

it('shows the empty history state when the class has no corrections', async () => {
  stubBook();
  server.use(http.get(`${API}/program-sections/:id/class-sessions/:date/revisions`, () => HttpResponse.json([])));
  renderBook('docente');
  await userEvent.click(await screen.findByRole('button', { name: /Abrir clase del lun 14\/12/ }));
  expect(await screen.findByText('Sin correcciones.')).toBeInTheDocument();
});

it('keeps the class read only for staff without permission to edit', async () => {
  stubBook();
  renderBook('preceptor');
  await userEvent.click(await screen.findByRole('button', { name: /Abrir clase del lun 14\/12/ }));
  expect(screen.getByText(/Solo lectura/)).toBeInTheDocument();
  expect(screen.queryByLabelText('Motivo de la corrección')).not.toBeInTheDocument();
  expect(screen.queryByRole('button', { name: 'Guardar corrección' })).not.toBeInTheDocument();
});

it('turns the class read only when the server denies the teacher access', async () => {
  stubBook();
  server.use(
    http.patch(`${API}/program-sections/5/class-sessions/2026-12-16`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })),
  );
  renderBook('docente');
  await userEvent.click(await screen.findByRole('button', { name: /Abrir clase del mié 16\/12/ }));
  await userEvent.type(screen.getByLabelText('Tema dictado'), 'Derivada');
  await userEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }));
  expect(await screen.findByText(/No tenés permiso para editar el tema de esta clase/)).toBeInTheDocument();
  expect(toast.error).toHaveBeenCalledWith('No tenés permiso para hacer esto.');
  expect(screen.queryByLabelText('Tema dictado')).not.toBeInTheDocument();
});

  it('shows the forbidden state', async () => {
    server.use(http.get(`${API}/program-sections/:id/class-book`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderBook('preceptor');
    expect(await screen.findByText(/No tenés acceso a esta pantalla/)).toBeInTheDocument();
  });
});
