import { afterEach, describe, expect, it, vi } from 'vitest';
import { toBlob } from 'html-to-image';
import { captureScreenAsFile } from './screenCapture';

vi.mock('html-to-image', () => ({ toBlob: vi.fn() }));

afterEach(() => {
  vi.mocked(toBlob).mockReset();
});

function pngBlob() {
  return new Blob([new Uint8Array([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a])], { type: 'image/png' });
}

describe('captureScreenAsFile', () => {
  it('givenRenderedPage_whenCapturing_thenReturnsPngFileNamedAsScreenshot', async () => {
    vi.mocked(toBlob).mockResolvedValue(pngBlob());

    const file = await captureScreenAsFile();

    expect(file.name).toBe('captura-de-pantalla.png');
    expect(file.type).toBe('image/png');
  });

  it('givenFeedbackUiNode_whenCapturing_thenLeavesItOutOfTheCapture', async () => {
    vi.mocked(toBlob).mockResolvedValue(pngBlob());
    await captureScreenAsFile();
    const { filter } = vi.mocked(toBlob).mock.calls[0][1];
    const feedbackNode = document.createElement('div');
    feedbackNode.setAttribute('data-feedback-ui', '');

    expect(filter(feedbackNode)).toBe(false);
    expect(filter(document.createElement('main'))).toBe(true);
  });

  it('givenEmptyCapture_whenCapturing_thenRejects', async () => {
    vi.mocked(toBlob).mockResolvedValue(null);

    await expect(captureScreenAsFile()).rejects.toThrow('La captura salió vacía.');
  });
});
