import { afterEach, describe, expect, it, vi } from 'vitest';
import { act, renderHook, waitFor } from '@testing-library/react';
import { FeedbackImageError, prepareFeedbackImages } from '@/lib/feedbackImages';
import { useFeedbackImages } from './useFeedbackImages';

vi.mock('@/lib/feedbackImages', async (importOriginal) => ({
  ...(await importOriginal()),
  prepareFeedbackImages: vi.fn(async (files) => files),
}));

const LIMITS = { maxImages: 3, maxImageBytes: 5 * 1024 * 1024, maxTotalBytes: 10 * 1024 * 1024 };

function imageOf(name, sizeInBytes) {
  return new File([new Uint8Array(sizeInBytes)], name, { type: 'image/jpeg' });
}

afterEach(() => {
  vi.mocked(prepareFeedbackImages).mockClear();
  vi.mocked(prepareFeedbackImages).mockImplementation(async (files) => files);
});

describe('useFeedbackImages', () => {
  it('addsPreparedImageAndKeepsItsFileForSending', async () => {
    const { result } = renderHook(() => useFeedbackImages(LIMITS));
    const photo = imageOf('captura.jpg', 1000);
    await act(() => result.current.addImage(photo));

    expect(result.current.images).toHaveLength(1);
    expect(result.current.images[0]).toMatchObject({ name: 'captura.jpg', size: 1000 });
    expect(result.current.imageFiles).toEqual([photo]);
    expect(result.current.error).toBeNull();
  });

  it('refusesFourthImageWithCountMessage', async () => {
    const { result } = renderHook(() => useFeedbackImages(LIMITS));
    await act(() => result.current.addImage(imageOf('a.jpg', 10)));
    await act(() => result.current.addImage(imageOf('b.jpg', 10)));
    await act(() => result.current.addImage(imageOf('c.jpg', 10)));
    await act(() => result.current.addImage(imageOf('d.jpg', 10)));

    expect(result.current.images).toHaveLength(3);
    expect(result.current.canAddImage).toBe(false);
    expect(result.current.error).toBe('Podés adjuntar hasta 3 imágenes.');
  });

  it('rejectsImageThatPushesTotalOverTheLimit', async () => {
    const { result } = renderHook(() => useFeedbackImages({ ...LIMITS, maxTotalBytes: 2 * 1024 * 1024 }));
    await act(() => result.current.addImage(imageOf('a.jpg', 1.5 * 1024 * 1024)));
    await act(() => result.current.addImage(imageOf('b.jpg', 1.5 * 1024 * 1024)));

    expect(result.current.images).toHaveLength(1);
    expect(result.current.error).toBe('Las imágenes juntas superan los 2 MB.');
  });

  it('showsTheFormatMessageWhenBytesAreNotJpegOrPng', async () => {
    vi.mocked(prepareFeedbackImages).mockRejectedValueOnce(new FeedbackImageError('UNSUPPORTED_FORMAT'));
    const { result } = renderHook(() => useFeedbackImages(LIMITS));
    await act(() => result.current.addImage(imageOf('foto.webp', 10)));

    await waitFor(() => expect(result.current.error).toBe('Formato no admitido. Adjuntá una imagen JPG o PNG.'));
    expect(result.current.images).toHaveLength(0);
  });

  it('removesImageAndClearsItsError', async () => {
    const { result } = renderHook(() => useFeedbackImages(LIMITS));
    await act(() => result.current.addImage(imageOf('a.jpg', 10)));
    const [only] = result.current.images;
    act(() => result.current.removeImage(only.id));

    expect(result.current.images).toHaveLength(0);
  });
});
