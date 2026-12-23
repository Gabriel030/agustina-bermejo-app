import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { FeedbackCapturePreview } from './FeedbackCapturePreview';

function renderPreview(props = {}) {
  const handlers = { onAttach: vi.fn(), onDiscard: vi.fn() };
  render(<FeedbackCapturePreview previewUrl="blob:captura" error={null} {...handlers} {...props} />);
  return handlers;
}

describe('FeedbackCapturePreview', () => {
  it('givenCapturedScreen_whenShown_thenShowsItForReview', () => {
    renderPreview();

    expect(screen.getByRole('region', { name: 'Vista previa de la captura' })).toBeInTheDocument();
    expect(screen.getByRole('img', { name: 'Vista previa de la captura de pantalla' })).toHaveAttribute('src', 'blob:captura');
  });

  it('givenPreview_whenAttaching_thenAsksToAttach', async () => {
    const user = userEvent.setup();
    const handlers = renderPreview();

    await user.click(screen.getByRole('button', { name: 'Adjuntar' }));

    expect(handlers.onAttach).toHaveBeenCalledOnce();
    expect(handlers.onDiscard).not.toHaveBeenCalled();
  });

  it('givenPreview_whenDiscarding_thenAsksToDiscard', async () => {
    const user = userEvent.setup();
    const handlers = renderPreview();

    await user.click(screen.getByRole('button', { name: 'Descartar' }));

    expect(handlers.onDiscard).toHaveBeenCalledOnce();
    expect(handlers.onAttach).not.toHaveBeenCalled();
  });

  it('givenPreviewShown_whenMounted_thenFocusesAttachButton', () => {
    renderPreview();

    expect(screen.getByRole('button', { name: 'Adjuntar' })).toHaveFocus();
  });

  it('givenAttachFailure_whenShown_thenKeepsPreviewWithTheError', () => {
    renderPreview({ error: 'Esa imagen supera los 5 MB. Elegí una más chica.' });

    expect(screen.getByRole('region', { name: 'Vista previa de la captura' })).toBeInTheDocument();
    expect(screen.getByRole('alert')).toHaveTextContent('Esa imagen supera los 5 MB');
  });
});
