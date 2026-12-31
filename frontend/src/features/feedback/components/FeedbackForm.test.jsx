import { beforeEach, afterEach, describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { server } from '@/test/mocks/server';
import { submitFeedbackRateLimitedHandler } from '@/test/mocks/feedbackHandlers';
import { Toaster } from '@/components/ui/toaster';
import { FeedbackTab } from './FeedbackTab';
import { writeTabRole } from '@/lib/activeRole';

beforeEach(() => writeTabRole('DIRECTOR'));

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { id: 7, nombre: 'Ana', apellido: 'Pérez', roles: ['DIRECTOR'] }, roles: ['DIRECTOR'], logout: vi.fn() }),
}));

const DETECTED_ROUTE = '/inicio';
const UNDETECTED_ROUTE = '/ruta-que-no-existe';

afterEach(() => {
  setNavigatorOnline(true);
  window.dispatchEvent(new Event('online'));
  vi.restoreAllMocks();
  window.localStorage.clear();
});

function renderFeedbackAt(route) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={[route]}>
        <FeedbackTab />
        <Toaster />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

async function openForm(user) {
  await user.click(await screen.findByRole('button', { name: 'Enviar feedback' }));
  return screen.findByRole('dialog', { name: 'Enviar feedback' });
}

async function fillValidText(user, dialog) {
  await user.type(within(dialog).getByRole('textbox', { name: 'Título' }), 'No puedo guardar la nota');
  await user.type(within(dialog).getByRole('textbox', { name: 'Detalle' }), 'Al tocar Guardar queda cargando y no guarda.');
}

function captureSubmission() {
  return vi.spyOn(globalThis, 'fetch');
}

function submittedFormOf(fetchSpy) {
  const feedbackCall = fetchSpy.mock.calls.find(([input]) => String(input).endsWith('/feedback'));
  return feedbackCall?.[1].body ?? null;
}

async function metaOf(fetchSpy) {
  return JSON.parse(await submittedFormOf(fetchSpy).get('meta').text());
}

function setNavigatorOnline(online) {
  Object.defineProperty(window.navigator, 'onLine', { configurable: true, get: () => online });
}

function goOffline() {
  setNavigatorOnline(false);
  window.dispatchEvent(new Event('offline'));
}

describe('FeedbackForm', () => {
  it('submitsMultipartWithDetectedScreen', async () => {
    const user = userEvent.setup();
    const captured = captureSubmission();
    renderFeedbackAt(DETECTED_ROUTE);
    const dialog = await openForm(user);
    await fillValidText(user, dialog);
    await user.click(within(dialog).getByRole('button', { name: 'Enviar' }));

    await waitFor(() => expect(submittedFormOf(captured)).not.toBeNull());
    const meta = await metaOf(captured);
    expect(meta).toMatchObject({
      title: 'No puedo guardar la nota',
      aboutScreen: true,
      screenPattern: DETECTED_ROUTE,
      activeRole: 'DIRECTOR',
    });
    expect(meta.screenName).toEqual(expect.any(String));
    expect(meta).not.toHaveProperty('usuario');
    expect(meta.clientContext).toMatchObject({ viewport: expect.stringMatching(/^\d+x\d+$/), dpr: expect.any(Number) });
  });

  it('forcesNoWhenScreenIsNotDetected', async () => {
    const user = userEvent.setup();
    const captured = captureSubmission();
    renderFeedbackAt(UNDETECTED_ROUTE);
    const dialog = await openForm(user);

    expect(within(dialog).getByText('No pudimos detectar la pantalla.', { exact: false })).toBeInTheDocument();
    expect(within(dialog).queryByRole('radio', { name: /Sí, sobre/ })).not.toBeInTheDocument();
    expect(within(dialog).getByRole('radio', { name: 'No, es en general' })).toBeChecked();

    await fillValidText(user, dialog);
    await user.click(within(dialog).getByRole('button', { name: 'Enviar' }));

    await waitFor(() => expect(submittedFormOf(captured)).not.toBeNull());
    const meta = await metaOf(captured);
    expect(meta.aboutScreen).toBe(false);
    expect(meta).not.toHaveProperty('screenPattern');
    expect(meta).not.toHaveProperty('screenName');
  });

  it('showsFieldErrorsOnInvalidSubmit', async () => {
    const user = userEvent.setup();
    renderFeedbackAt(DETECTED_ROUTE);
    const dialog = await openForm(user);
    await user.click(within(dialog).getByRole('button', { name: 'Enviar' }));

    expect(await within(dialog).findByText('Escribí un título de al menos 3 letras.')).toBeInTheDocument();
    expect(within(dialog).getByText('Contanos un poco más: al menos 10 letras.')).toBeInTheDocument();
    expect(within(dialog).getByRole('textbox', { name: 'Título' })).toHaveFocus();
  });

  it('showsWhatIsSentList', async () => {
    const user = userEvent.setup();
    renderFeedbackAt(DETECTED_ROUTE);
    const dialog = await openForm(user);

    expect(within(dialog).getByText('Qué se envía')).toBeInTheDocument();
    expect(within(dialog).getByText('Tu nombre y el mail de tu cuenta, para que el equipo pueda escribirte.')).toBeInTheDocument();
    expect(within(dialog).getByText('Los últimos errores técnicos de esta sesión, sin datos personales.')).toBeInTheDocument();
  });

  it('keepsTextOnError', async () => {
    const user = userEvent.setup();
    server.use(submitFeedbackRateLimitedHandler);
    renderFeedbackAt(DETECTED_ROUTE);
    const dialog = await openForm(user);
    await fillValidText(user, dialog);
    await user.click(within(dialog).getByRole('button', { name: 'Enviar' }));

    expect(await within(dialog).findByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
    expect(within(dialog).getByRole('textbox', { name: 'Título' })).toHaveValue('No puedo guardar la nota');
    expect(within(dialog).getByRole('textbox', { name: 'Detalle' })).toHaveValue('Al tocar Guardar queda cargando y no guarda.');
  });

  it('keepsTextWhileOffline', async () => {
    const user = userEvent.setup();
    renderFeedbackAt(DETECTED_ROUTE);
    const dialog = await openForm(user);
    await fillValidText(user, dialog);
    goOffline();

    expect(await within(dialog).findByText(/Sin conexión\. Lo escrito sigue acá/)).toBeInTheDocument();
    expect(within(dialog).getByRole('textbox', { name: 'Título' })).toHaveValue('No puedo guardar la nota');
  });

  it('blocksSendWhileOffline', async () => {
    const user = userEvent.setup();
    renderFeedbackAt(DETECTED_ROUTE);
    const dialog = await openForm(user);
    await fillValidText(user, dialog);
    goOffline();

    expect(await within(dialog).findByRole('button', { name: 'Enviar' })).toBeDisabled();
  });

  it('successClosesAndAnnounces', async () => {
    const user = userEvent.setup();
    renderFeedbackAt(DETECTED_ROUTE);
    const dialog = await openForm(user);
    await fillValidText(user, dialog);
    await user.click(within(dialog).getByRole('button', { name: 'Enviar' }));

    await waitFor(() => expect(screen.queryByRole('dialog', { name: 'Enviar feedback' })).not.toBeInTheDocument());
    const announcement = await screen.findByText('Gracias, lo recibimos.');
    expect(announcement.closest('[role="status"]')).not.toBeNull();
  });
});
