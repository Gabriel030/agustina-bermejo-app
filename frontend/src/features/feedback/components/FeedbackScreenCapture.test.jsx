import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { toBlob } from 'html-to-image';
import { axe } from '@/test/axe';
import { Toaster } from '@/components/ui/toaster';
import { FeedbackTab } from './FeedbackTab';

vi.mock('html-to-image', () => ({ toBlob: vi.fn() }));

vi.mock('@/lib/feedbackImages', async (importOriginal) => ({
  ...(await importOriginal()),
  prepareFeedbackImages: vi.fn(async (files) => files),
}));

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { id: 7, nombre: 'Ana', apellido: 'Pérez', roles: ['DIRECTOR'] }, roles: ['DIRECTOR'], logout: vi.fn() }),
}));

const SCREEN_CAPTURE_ROUTE = '/director/inicio';
const CAPTURE_BUTTON_NAME = 'Sacar captura';
const PREVIEW_REGION_NAME = 'Vista previa de la captura';
const FORM_DIALOG_NAME = 'Enviar feedback';

beforeEach(() => {
  URL.createObjectURL = vi.fn(() => 'blob:captura');
  URL.revokeObjectURL = vi.fn();
});

afterEach(() => {
  vi.mocked(toBlob).mockReset();
  vi.restoreAllMocks();
  window.localStorage.clear();
});

function capturedPng() {
  return new Blob([new Uint8Array([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a])], { type: 'image/png' });
}

function renderFeedbackTab() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={[SCREEN_CAPTURE_ROUTE]}>
        <FeedbackTab />
        <Toaster />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

async function openForm(user) {
  await user.click(await screen.findByRole('button', { name: 'Enviar feedback' }));
  return screen.findByRole('dialog', { name: FORM_DIALOG_NAME });
}

async function pressCaptureButton(user, dialog) {
  await user.click(within(dialog).getByRole('button', { name: CAPTURE_BUTTON_NAME }));
}

function deferredCapture() {
  let resolveCapture;
  const pending = new Promise((resolve) => {
    resolveCapture = resolve;
  });
  vi.mocked(toBlob).mockReturnValueOnce(pending);
  return resolveCapture;
}

describe('FeedbackTab screen capture', () => {
  it('givenDesktop_whenCapturingScreen_thenPreviewOpensAndAttachingAddsTheCapture', async () => {
    const user = userEvent.setup();
    vi.mocked(toBlob).mockResolvedValue(capturedPng());
    renderFeedbackTab();
    const dialog = await openForm(user);

    await pressCaptureButton(user, dialog);
    const preview = await screen.findByRole('region', { name: PREVIEW_REGION_NAME });
    await waitFor(() => expect(within(preview).getByRole('button', { name: 'Adjuntar' })).toHaveFocus());
    await user.click(within(preview).getByRole('button', { name: 'Adjuntar' }));

    expect(await screen.findByRole('img', { name: 'Imagen adjunta 1: captura-de-pantalla.png' })).toBeInTheDocument();
    await waitFor(() => expect(screen.queryByRole('region', { name: PREVIEW_REGION_NAME })).not.toBeInTheDocument());
  });

  it('givenCaptureRunning_whenCapturing_thenFeedbackFormIsHiddenUntilCaptureEnds', async () => {
    const user = userEvent.setup();
    const finishCapture = deferredCapture();
    renderFeedbackTab();
    const dialog = await openForm(user);

    await pressCaptureButton(user, dialog);

    await waitFor(() => expect(screen.queryByRole('dialog', { name: FORM_DIALOG_NAME })).not.toBeInTheDocument());
    finishCapture(capturedPng());
    expect(await screen.findByRole('region', { name: PREVIEW_REGION_NAME })).toBeInTheDocument();
  });

  it('givenCaptureFails_whenCapturing_thenNoticeIsShownAndWrittenTextIsKept', async () => {
    const user = userEvent.setup();
    vi.mocked(toBlob).mockRejectedValue(new Error('canvas tainted'));
    renderFeedbackTab();
    const dialog = await openForm(user);
    await user.type(within(dialog).getByRole('textbox', { name: 'Título' }), 'No puedo guardar la nota');

    await pressCaptureButton(user, dialog);

    const reopened = await screen.findByRole('dialog', { name: FORM_DIALOG_NAME });
    expect(within(reopened).getByRole('alert')).toHaveTextContent('No pudimos sacar la captura de pantalla.');
    expect(within(reopened).getByRole('textbox', { name: 'Título' })).toHaveValue('No puedo guardar la nota');
    await waitFor(() => expect(within(reopened).getByRole('button', { name: CAPTURE_BUTTON_NAME })).toHaveFocus());
  });

  it('givenPreview_whenDiscarding_thenNothingIsAttachedAndFocusReturnsToCaptureButton', async () => {
    const user = userEvent.setup();
    vi.mocked(toBlob).mockResolvedValue(capturedPng());
    renderFeedbackTab();
    const dialog = await openForm(user);
    await pressCaptureButton(user, dialog);
    const preview = await screen.findByRole('region', { name: PREVIEW_REGION_NAME });

    await user.click(within(preview).getByRole('button', { name: 'Descartar' }));

    await waitFor(() => expect(screen.queryByRole('region', { name: PREVIEW_REGION_NAME })).not.toBeInTheDocument());
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:captura');
    expect(screen.queryByRole('img', { name: /Imagen adjunta/ })).not.toBeInTheDocument();
    await waitFor(() => expect(within(screen.getByRole('dialog', { name: FORM_DIALOG_NAME })).getByRole('button', { name: CAPTURE_BUTTON_NAME })).toHaveFocus());
  });

  it('givenPreviewOpen_whenRunningAccessibilityCheck_thenNoViolations', async () => {
    const user = userEvent.setup();
    vi.mocked(toBlob).mockResolvedValue(capturedPng());
    renderFeedbackTab();
    const dialog = await openForm(user);
    await pressCaptureButton(user, dialog);
    await screen.findByRole('region', { name: PREVIEW_REGION_NAME });

    expect(await axe(document.body)).toHaveNoViolations();
  });

  it('givenMobileViewport_whenFormOpens_thenNoCaptureButtonIsOffered', async () => {
    const user = userEvent.setup();
    vi.spyOn(window, 'matchMedia').mockImplementation((query) => ({
      matches: query === '(max-width: 767px)',
      media: query,
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
    }));
    renderFeedbackTab();
    const sheet = await openForm(user);

    expect(within(sheet).queryByRole('button', { name: CAPTURE_BUTTON_NAME })).not.toBeInTheDocument();
    expect(within(sheet).getByRole('button', { name: 'Adjuntar imagen' })).toBeInTheDocument();
  });
});
