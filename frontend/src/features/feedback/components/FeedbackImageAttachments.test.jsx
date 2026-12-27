import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { FeedbackImageAttachments } from './FeedbackImageAttachments';

const CONFIG = { maxImages: 3, maxImageBytes: 5 * 1024 * 1024, maxTotalBytes: 10 * 1024 * 1024 };

const ATTACHED = [
  { id: 1, name: 'captura.jpg', size: 412 * 1024, file: new File([], 'captura.jpg') },
  { id: 2, name: 'detalle.png', size: 890 * 1024, file: new File([], 'detalle.png') },
];

function renderAttachments(props = {}) {
  const handlers = { onAddImage: vi.fn(), onRemoveImage: vi.fn() };
  render(
    <FeedbackImageAttachments
      images={[]}
      canAddImage
      config={CONFIG}
      error={null}
      onAddImage={handlers.onAddImage}
      onRemoveImage={handlers.onRemoveImage}
      {...props}
    />,
  );
  return handlers;
}

describe('FeedbackImageAttachments', () => {
  it('showsAttachedCountAsTwoOfThree', () => {
    renderAttachments({ images: ATTACHED });
    expect(screen.getByText('2 de 3')).toBeInTheDocument();
  });

  it('removesImageThroughItsNamedButton', async () => {
    const user = userEvent.setup();
    const handlers = renderAttachments({ images: ATTACHED });
    await user.click(screen.getByRole('button', { name: 'Quitar imagen 2' }));
    expect(handlers.onRemoveImage).toHaveBeenCalledWith(2);
  });

  it('namesEachAttachedImageForScreenReaders', () => {
    renderAttachments({ images: ATTACHED });
    expect(screen.getByRole('img', { name: 'Imagen adjunta 1: captura.jpg' })).toBeInTheDocument();
  });

  it('hidesAddButtonWhenTheLimitIsReached', () => {
    renderAttachments({ images: ATTACHED, canAddImage: false });
    expect(screen.queryByRole('button', { name: 'Adjuntar imagen' })).not.toBeInTheDocument();
  });

  it('warnsAboutPersonalDataOnlyWhenAnImageIsAttached', () => {
    const { unmount } = render(
      <FeedbackImageAttachments images={[]} canAddImage config={CONFIG} error={null} onAddImage={vi.fn()} onRemoveImage={vi.fn()} />,
    );
    expect(screen.queryByText(/no la adjuntes/)).not.toBeInTheDocument();
    unmount();
    renderAttachments({ images: ATTACHED });
    expect(screen.getByText(/no la adjuntes/)).toBeInTheDocument();
  });

  it('associatesImageErrorWithTheAddButton', () => {
    renderAttachments({ error: 'Esa imagen supera los 5 MB. Elegí una más chica.' });
    const alert = screen.getByRole('alert');
    expect(alert).toHaveTextContent('Esa imagen supera los 5 MB');
    expect(screen.getByRole('button', { name: 'Adjuntar imagen' })).toHaveAttribute('aria-describedby', alert.id);
  });
});

describe('FeedbackImageAttachments screen capture', () => {
  it('givenCaptureAvailable_whenRendered_thenOffersSacarCapturaButton', () => {
    renderAttachments({ onCaptureScreen: vi.fn() });
    expect(screen.getByRole('button', { name: 'Sacar captura' })).toBeInTheDocument();
  });

  it('givenCaptureUnavailable_whenRendered_thenDoesNotOfferCaptureButton', () => {
    renderAttachments();
    expect(screen.queryByRole('button', { name: 'Sacar captura' })).not.toBeInTheDocument();
  });

  it('givenCaptureButton_whenPressed_thenStartsScreenCapture', async () => {
    const user = userEvent.setup();
    const onCaptureScreen = vi.fn();
    renderAttachments({ onCaptureScreen });
    await user.click(screen.getByRole('button', { name: 'Sacar captura' }));
    expect(onCaptureScreen).toHaveBeenCalledOnce();
  });

  it('givenCaptureFailed_whenRendered_thenAnnouncesTheFailureAsAlert', () => {
    renderAttachments({ onCaptureScreen: vi.fn(), captureError: 'No pudimos sacar la captura de pantalla.' });
    expect(screen.getByRole('alert')).toHaveTextContent('No pudimos sacar la captura de pantalla.');
  });
});
