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
    expect(toast.success).toHaveBeenCalledWith('Tema guardado.');
  });

  it('keeps a loaded topic read only for the teacher', async () => {
    stubBook();
    renderBook('docente');
    await userEvent.click(await screen.findByRole('button', { name: /Abrir clase del lun 14\/12/ }));
    expect(screen.getByText(/Solo lectura/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Guardar cambios' })).not.toBeInTheDocument();
  });

  it('shows the forbidden state', async () => {
    server.use(http.get(`${API}/program-sections/:id/class-book`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderBook('preceptor');
    expect(await screen.findByText(/No tenés acceso a esta pantalla/)).toBeInTheDocument();
  });
});
