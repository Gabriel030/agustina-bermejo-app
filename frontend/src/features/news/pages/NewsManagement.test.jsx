import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Toaster } from '@/components/ui/toaster';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { axe } from '@/test/axe';
import { errorBody } from '@/test/fixtures/errors';
import { managedNewsItems, newsItem, newsItemsListHandler } from '@/test/mocks/newsItemHandlers';
import { NewsManagement } from '@/features/news/pages/NewsManagement';

const API = 'http://localhost:8080';

function renderPage() {
  return renderWithProviders(
    <>
      <NewsManagement />
      <Toaster />
    </>,
  );
}

function capture(method, path, response) {
  const calls = [];
  server.use(
    http[method](`${API}${path}`, async ({ request, params }) => {
      const body = request.headers.get('content-type')?.includes('application/json') ? await request.json() : null;
      calls.push({ params, body });
      return response ? response({ params, body }) : HttpResponse.json(newsItem({ id: Number(params.id ?? 9) }));
    }),
  );
  return calls;
}

async function loaded(items = managedNewsItems) {
  server.use(newsItemsListHandler(items));
  const view = renderPage();
  await screen.findByRole('button', { name: items[0]?.title ?? 'Nueva novedad' });
  return view;
}

describe('NewsManagement', () => {
  it('lists the news items with status, link and counters in the segmented control', async () => {
    await loaded();

    expect(screen.getByRole('heading', { level: 1, name: 'Novedades' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Todas/ })).toHaveTextContent('3');
    expect(screen.getByRole('button', { name: /Publicadas/ })).toHaveTextContent('2');
    expect(screen.getByRole('button', { name: /Borradores/ })).toHaveTextContent('1');
    const row = screen.getByRole('button', { name: 'Cierre de oficinas por fiestas' }).closest('tr');
    expect(within(row).getByText('Borrador')).toBeInTheDocument();
    expect(within(row).getByRole('button', { name: 'Publicar Cierre de oficinas por fiestas' })).toBeInTheDocument();
    const published = screen.getByRole('button', { name: 'Muestra anual de producciones' }).closest('tr');
    expect(within(published).getByText('Publicada')).toBeInTheDocument();
    expect(within(published).getByText('instituto.example/muestra')).toBeInTheDocument();
    expect(within(published).getByRole('button', { name: 'Retirar Muestra anual de producciones' })).toBeInTheDocument();
  });

  it('filters by status with the segmented control', async () => {
    const user = userEvent.setup();
    await loaded();

    await user.click(screen.getByRole('button', { name: /Borradores/ }));

    expect(screen.getByRole('button', { name: 'Cierre de oficinas por fiestas' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Muestra anual de producciones' })).not.toBeInTheDocument();
  });

  it('searches by title and shows the filtered empty state with a way back', async () => {
    const user = userEvent.setup();
    await loaded();

    await user.type(screen.getByRole('searchbox', { name: 'Buscar novedades' }), 'inscripciones');
    await waitFor(() => expect(screen.queryByRole('button', { name: 'Cierre de oficinas por fiestas' })).not.toBeInTheDocument());
    expect(screen.getByRole('button', { name: 'Inscripciones 2027 abiertas' })).toBeInTheDocument();

    await user.clear(screen.getByRole('searchbox', { name: 'Buscar novedades' }));
    await user.type(screen.getByRole('searchbox', { name: 'Buscar novedades' }), 'zzz');
    expect(await screen.findByText('Ninguna novedad coincide con la búsqueda')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Limpiar búsqueda' }));
    expect(await screen.findByRole('button', { name: 'Cierre de oficinas por fiestas' })).toBeInTheDocument();
  });

  it('shows the empty state with Crear novedad when there are none', async () => {
    const user = userEvent.setup();
    server.use(newsItemsListHandler([]));
    renderPage();

    expect(await screen.findByText('Todavía no hay novedades')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Crear novedad' }));
    expect(await screen.findByRole('dialog', { name: 'Nueva novedad' })).toBeInTheDocument();
  });

  it('shows the error state and retries', async () => {
    const user = userEvent.setup();
    server.use(http.get(`${API}/news-items`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderPage();

    const retry = await screen.findByRole('button', { name: /Reintentar/ });
    server.use(newsItemsListHandler(managedNewsItems));
    await user.click(retry);
    expect(await screen.findByRole('button', { name: 'Muestra anual de producciones' })).toBeInTheDocument();
  });

  it('creates a draft after validating title, text and link', async () => {
    const user = userEvent.setup();
    await loaded();
    const calls = capture('post', '/news-items', () => HttpResponse.json(newsItem({ id: 9 }), { status: 201 }));

    await user.click(screen.getByRole('button', { name: 'Nueva novedad' }));
    const sheet = await screen.findByRole('dialog', { name: 'Nueva novedad' });
    expect(within(sheet).getAllByText(/\(opcional\)/).length).toBeGreaterThan(0);
    expect(sheet.textContent).not.toContain('*');
    await user.type(within(sheet).getByLabelText('Enlace (opcional)'), 'http://inseguro.example');
    await user.click(within(sheet).getByRole('button', { name: 'Guardar borrador' }));

    expect(await within(sheet).findByText('Escribí un título.')).toBeInTheDocument();
    expect(within(sheet).getByText('Escribí el texto.')).toBeInTheDocument();
    expect(within(sheet).getByText(/Usá una dirección que empiece con https:\/\//)).toBeInTheDocument();
    expect(calls).toHaveLength(0);

    await user.type(within(sheet).getByLabelText('Título'), 'Feria de ciencias');
    await user.type(within(sheet).getByLabelText('Texto'), 'Sábado a las 10.');
    await user.clear(within(sheet).getByLabelText('Enlace (opcional)'));
    await user.type(within(sheet).getByLabelText('Enlace (opcional)'), '/alumno/calendario');
    expect(within(sheet).getByRole('region', { name: 'Vista previa de la novedad' })).toHaveTextContent('Feria de ciencias');
    await user.click(within(sheet).getByRole('button', { name: 'Guardar borrador' }));

    await waitFor(() => expect(calls).toHaveLength(1));
    expect(calls[0].body).toEqual({
      title: 'Feria de ciencias',
      body: 'Sábado a las 10.',
      linkUrl: '/alumno/calendario',
      visibleFrom: null,
      visibleUntil: null,
      audience: ['ALUMNO'],
    });
    expect(await screen.findByText('Novedad guardada como borrador.')).toBeInTheDocument();
  });

  it('sends validity dates and the chosen audience, and rejects an end before the start', async () => {
    const user = userEvent.setup();
    await loaded();
    const calls = capture('post', '/news-items', () => HttpResponse.json(newsItem({ id: 9 }), { status: 201 }));

    await user.click(screen.getByRole('button', { name: 'Nueva novedad' }));
    const sheet = await screen.findByRole('dialog', { name: 'Nueva novedad' });
    await user.type(within(sheet).getByLabelText('Título'), 'Receso');
    await user.type(within(sheet).getByLabelText('Texto'), 'Hay receso.');
    await user.type(within(sheet).getByLabelText(/Visible desde/), '2030-02-01');
    await user.type(within(sheet).getByLabelText(/Visible hasta/), '2030-01-01');
    await user.click(within(sheet).getByRole('button', { name: 'Guardar borrador' }));
    expect(await within(sheet).findByText('La fecha «hasta» no puede ser anterior a «desde».')).toBeInTheDocument();
    expect(calls).toHaveLength(0);

    await user.clear(within(sheet).getByLabelText(/Visible hasta/));
    await user.type(within(sheet).getByLabelText(/Visible hasta/), '2030-03-01');
    await user.click(within(sheet).getByRole('button', { name: 'Docentes' }));
    await user.click(within(sheet).getByRole('button', { name: 'Guardar borrador' }));

    await waitFor(() => expect(calls).toHaveLength(1));
    expect(calls[0].body).toMatchObject({ visibleFrom: '2030-02-01', visibleUntil: '2030-03-01', audience: ['ALUMNO', 'DOCENTE'] });
  });

  it('asks for at least one role before publishing', async () => {
    const user = userEvent.setup();
    await loaded();
    const calls = capture('post', '/news-items', () => HttpResponse.json(newsItem({ id: 9 }), { status: 201 }));

    await user.click(screen.getByRole('button', { name: 'Nueva novedad' }));
    const sheet = await screen.findByRole('dialog', { name: 'Nueva novedad' });
    await user.type(within(sheet).getByLabelText('Título'), 'Aviso');
    await user.type(within(sheet).getByLabelText('Texto'), 'Texto.');
    await user.click(within(sheet).getByRole('button', { name: 'Alumnos' }));
    await user.click(within(sheet).getByRole('button', { name: 'Guardar y publicar' }));

    expect(await within(sheet).findByText('Elegí al menos un rol para publicar.')).toBeInTheDocument();
    expect(calls).toHaveLength(0);
  });

  it('moves an item down and sends the new order', async () => {
    const user = userEvent.setup();
    await loaded();
    const calls = capture('put', '/news-items/order', () => HttpResponse.json(managedNewsItems));

    await user.click(screen.getByRole('button', { name: 'Bajar Muestra anual de producciones' }));

    await waitFor(() => expect(calls).toHaveLength(1));
    expect(calls[0].body).toEqual({ ids: [2, 1, 3] });
    expect(await screen.findByText('Orden guardado: el Inicio lo respeta.')).toBeInTheDocument();
  });

  it('blocks reordering while searching and marks scheduled and expired items', async () => {
    const user = userEvent.setup();
    await loaded([
      newsItem({ id: 1, displayOrder: 1, title: 'Futura', status: 'PUBLISHED', publishedAt: '2026-12-11T08:00:00', visibleFrom: '2999-01-01' }),
      newsItem({ id: 2, displayOrder: 2, title: 'Pasada', status: 'PUBLISHED', publishedAt: '2026-12-11T08:00:00', visibleUntil: '2000-01-01' }),
    ]);

    expect(screen.getByText('Programada')).toBeInTheDocument();
    expect(screen.getByText('Vencida')).toBeInTheDocument();
    await user.type(screen.getByRole('searchbox', { name: 'Buscar novedades' }), 'Fut');
    await waitFor(() => expect(screen.getByRole('button', { name: 'Bajar Futura' })).toBeDisabled());
  });

  it('filters by scheduled and expired and keeps the visible counter on the live ones', async () => {
    const user = userEvent.setup();
    await loaded([
      newsItem({ id: 1, displayOrder: 1, title: 'Futura', status: 'PUBLISHED', publishedAt: '2026-12-11T08:00:00', visibleFrom: '2999-01-01' }),
      newsItem({ id: 2, displayOrder: 2, title: 'Pasada', status: 'PUBLISHED', publishedAt: '2026-12-11T08:00:00', visibleUntil: '2000-01-01' }),
      newsItem({ id: 3, displayOrder: 3, title: 'Vigente', status: 'PUBLISHED', publishedAt: '2026-12-11T08:00:00' }),
    ]);

    expect(screen.getByTestId('news-visible-cap')).toHaveTextContent('1 de 5');
    await user.click(screen.getByRole('button', { name: /Programadas/ }));
    expect(screen.getByRole('button', { name: 'Futura' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Pasada' })).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Vencidas/ }));
    expect(screen.getByRole('button', { name: 'Pasada' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Vigente' })).not.toBeInTheDocument();
  });

  it('edits an item and sends a null link when it is cleared', async () => {
    const user = userEvent.setup();
    await loaded();
    const calls = capture('put', '/news-items/:id');

    await user.click(screen.getByRole('button', { name: 'Muestra anual de producciones' }));
    const sheet = await screen.findByRole('dialog', { name: 'Editar novedad' });
    expect(within(sheet).getByLabelText('Enlace (opcional)')).toHaveValue('https://instituto.example/muestra');
    await user.clear(within(sheet).getByLabelText('Enlace (opcional)'));
    await user.click(within(sheet).getByRole('button', { name: 'Guardar cambios' }));

    await waitFor(() => expect(calls).toHaveLength(1));
    expect(calls[0].params.id).toBe('1');
    expect(calls[0].body.linkUrl).toBeNull();
  });

  it('publishes a draft only after confirming', async () => {
    const user = userEvent.setup();
    await loaded();
    const calls = capture('post', '/news-items/:id/publish');

    await user.click(screen.getByRole('button', { name: 'Publicar Cierre de oficinas por fiestas' }));
    const dialog = await screen.findByRole('alertdialog', { name: 'Publicar novedad' });
    expect(calls).toHaveLength(0);
    await user.click(within(dialog).getByRole('button', { name: 'Publicar novedad' }));

    await waitFor(() => expect(calls).toHaveLength(1));
    expect(calls[0].params.id).toBe('3');
    expect(await screen.findByText('Novedad publicada.')).toBeInTheDocument();
  });

  it('explains that the limit of five was reached when publishing', async () => {
    const user = userEvent.setup();
    await loaded();
    capture('post', '/news-items/:id/publish', () =>
      HttpResponse.json(errorBody('PUBLISHED_NEWS_ITEM_LIMIT_REACHED'), { status: 409 }),
    );

    await user.click(screen.getByRole('button', { name: 'Publicar Cierre de oficinas por fiestas' }));
    const dialog = await screen.findByRole('alertdialog', { name: 'Publicar novedad' });
    await user.click(within(dialog).getByRole('button', { name: 'Publicar novedad' }));

    expect(await screen.findByText('Ya hay 5 novedades publicadas. Retirá una antes de publicar otra.')).toBeInTheDocument();
  });

  it('warns when five are already published', async () => {
    const published = [1, 2, 3, 4, 5].map((id) => newsItem({ id, title: `Novedad ${id}`, status: 'PUBLISHED' }));
    await loaded(published);

    expect(screen.getByText('Ya hay 5 novedades publicadas. Retirá una para poder publicar otra.')).toBeInTheDocument();
  });

  it('withdraws a published item after confirming', async () => {
    const user = userEvent.setup();
    await loaded();
    const calls = capture('post', '/news-items/:id/withdraw');

    await user.click(screen.getByRole('button', { name: 'Retirar Muestra anual de producciones' }));
    const dialog = await screen.findByRole('alertdialog', { name: 'Retirar novedad' });
    await user.click(within(dialog).getByRole('button', { name: 'Retirar novedad' }));

    await waitFor(() => expect(calls).toHaveLength(1));
    expect(await screen.findByText('Novedad retirada.')).toBeInTheDocument();
  });

  it('deletes an item from the sheet after confirming', async () => {
    const user = userEvent.setup();
    await loaded();
    const calls = capture('delete', '/news-items/:id', () => new HttpResponse(null, { status: 204 }));

    await user.click(screen.getByRole('button', { name: 'Cierre de oficinas por fiestas' }));
    const sheet = await screen.findByRole('dialog', { name: 'Editar novedad' });
    await user.click(within(sheet).getByRole('button', { name: 'Eliminar' }));
    const confirm = await screen.findByRole('alertdialog', { name: 'Eliminar novedad' });
    await user.click(within(confirm).getByRole('button', { name: 'Eliminar novedad' }));

    await waitFor(() => expect(calls).toHaveLength(1));
    expect(await screen.findByText('Novedad eliminada.')).toBeInTheDocument();
  });

  it('shows how many items are visible in the Inicio out of five', async () => {
    await loaded();

    expect(screen.getByTestId('news-visible-cap')).toHaveTextContent('Visibles en el Inicio: 2 de 5');
  });

  it('deletes a published item from the row menu and warns about the impact', async () => {
    const user = userEvent.setup();
    await loaded();
    const calls = capture('delete', '/news-items/:id', () => new HttpResponse(null, { status: 204 }));

    await user.click(screen.getByRole('button', { name: 'Acciones de Muestra anual de producciones' }));
    await user.click(await screen.findByRole('menuitem', { name: 'Eliminar' }));
    const confirm = await screen.findByRole('alertdialog', { name: 'Eliminar novedad' });
    expect(confirm).toHaveTextContent('el alumnado deja de verla en su Inicio');
    await user.click(within(confirm).getByRole('button', { name: 'Eliminar novedad' }));

    await waitFor(() => expect(calls).toHaveLength(1));
    expect(calls[0].params.id).toBe('1');
    expect(await screen.findByText('Novedad eliminada.')).toBeInTheDocument();
  });

  it('previews an item as the student sees it, on desktop and phone', async () => {
    const user = userEvent.setup();
    await loaded();

    await user.click(screen.getByRole('button', { name: 'Acciones de Cierre de oficinas por fiestas' }));
    await user.click(await screen.findByRole('menuitem', { name: 'Vista previa' }));
    const dialog = await screen.findByRole('dialog', { name: 'Así lo ve el alumnado' });
    expect(within(dialog).getByRole('region', { name: 'Vista previa de la novedad' })).toHaveTextContent('Cierre de oficinas por fiestas');
    await user.click(within(dialog).getByRole('radio', { name: 'Celular' }));
    expect(within(dialog).getByRole('radio', { name: 'Celular' })).toBeChecked();
  });

  it('keeps the text and explains the failure when saving fails', async () => {
    const user = userEvent.setup();
    await loaded();
    capture('post', '/news-items', () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 }));

    await user.click(screen.getByRole('button', { name: 'Nueva novedad' }));
    const sheet = await screen.findByRole('dialog', { name: 'Nueva novedad' });
    await user.type(within(sheet).getByLabelText('Título'), 'Feria de ciencias');
    await user.type(within(sheet).getByLabelText('Texto'), 'Sábado a las 10.');
    await user.click(within(sheet).getByRole('button', { name: 'Guardar borrador' }));

    expect(await within(sheet).findByText('No se pudo guardar. Tu texto sigue acá.')).toBeInTheDocument();
    expect(within(sheet).getByLabelText('Título')).toHaveValue('Feria de ciencias');
  });

  it('saves and publishes a new item in one step', async () => {
    const user = userEvent.setup();
    await loaded();
    const created = capture('post', '/news-items', () => HttpResponse.json(newsItem({ id: 9 }), { status: 201 }));
    const published = capture('post', '/news-items/:id/publish');

    await user.click(screen.getByRole('button', { name: 'Nueva novedad' }));
    const sheet = await screen.findByRole('dialog', { name: 'Nueva novedad' });
    await user.type(within(sheet).getByLabelText('Título'), 'Feria de ciencias');
    await user.type(within(sheet).getByLabelText('Texto'), 'Sábado a las 10.');
    await user.click(within(sheet).getByRole('button', { name: 'Guardar y publicar' }));

    await waitFor(() => expect(published).toHaveLength(1));
    expect(created).toHaveLength(1);
    expect(published[0].params.id).toBe('9');
    expect(await screen.findByText('Novedad publicada.')).toBeInTheDocument();
  });

  it('has no accessibility violations', async () => {
    const { container } = await loaded();

    expect(await axe(container)).toHaveNoViolations();
  });
});
