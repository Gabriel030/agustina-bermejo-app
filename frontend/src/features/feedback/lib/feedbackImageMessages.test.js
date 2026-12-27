import { describe, expect, it } from 'vitest';
import { feedbackImageErrorMessage } from './feedbackImageMessages';

const limits = { maxImages: 3, maxImageBytes: 5 * 1024 * 1024, maxTotalBytes: 10 * 1024 * 1024 };

describe('feedbackImageErrorMessage', () => {
  it('namesTheConfiguredLimitsForSizeAndCount', () => {
    expect(feedbackImageErrorMessage('TOO_MANY_IMAGES', limits)).toBe('Podés adjuntar hasta 3 imágenes.');
    expect(feedbackImageErrorMessage('IMAGE_TOO_LARGE', limits)).toBe('Esa imagen supera los 5 MB. Elegí una más chica.');
    expect(feedbackImageErrorMessage('TOTAL_TOO_LARGE', limits)).toBe('Las imágenes juntas superan los 10 MB.');
  });

  it('explainsUnsupportedFormatAndEncodingFailure', () => {
    expect(feedbackImageErrorMessage('UNSUPPORTED_FORMAT', limits)).toBe('Formato no admitido. Adjuntá una imagen JPG o PNG.');
    expect(feedbackImageErrorMessage('ENCODING_FAILED', limits)).toBe('No pudimos preparar la imagen. Probá con otra.');
  });

  it('fallsBackToGenericMessageForUnknownCode', () => {
    expect(feedbackImageErrorMessage(undefined, limits)).toBe('No pudimos adjuntar la imagen.');
  });
});
