import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { prepareFeedbackImages, targetSizeWithin } from './feedbackImages';

const LIMITS = { maxImages: 3, maxImageBytes: 5 * 1024 * 1024, maxTotalBytes: 10 * 1024 * 1024 };
const JPEG_BYTES = [0xff, 0xd8, 0xff, 0xe0, 0x00, 0x10, 0x4a, 0x46, 0x49, 0x46];
const JPEG_WITH_EXIF_BYTES = [0xff, 0xd8, 0xff, 0xe1, 0x00, 0x08, 0x45, 0x78, 0x69, 0x66, 0x00, 0x00];
const PNG_BYTES = [0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x00, 0x00];
const GIF_BYTES = [0x47, 0x49, 0x46, 0x38, 0x39, 0x61, 0x01, 0x00];

function imageFile(bytes, name = 'captura.jpg', type = 'image/jpeg') {
  return new File([new Uint8Array(bytes)], name, { type });
}

async function bytesOf(file) {
  return new Uint8Array(await file.arrayBuffer());
}

describe('feedback images', () => {
  let encodedSizes;
  let encodedBytes;

  beforeEach(() => {
    encodedSizes = [];
    encodedBytes = [0xff, 0xd8, 0xff, 0xdb, 0x00, 0x43];
    vi.stubGlobal('createImageBitmap', async () => ({ width: 4000, height: 3000, close() {} }));
    vi.spyOn(HTMLCanvasElement.prototype, 'getContext').mockImplementation(() => ({
      drawImage() {},
      getImageData: (_x, _y, width, height) => ({ data: new Uint8ClampedArray(width * height * 4).fill(255) }),
    }));
    vi.spyOn(HTMLCanvasElement.prototype, 'toBlob').mockImplementation(function encode(callback, type) {
      encodedSizes.push({ width: this.width, height: this.height });
      callback(new Blob([new Uint8Array(encodedBytes)], { type }));
    });
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('rejectsFileWhoseBytesAreNotJpegOrPng', async () => {
    await expect(prepareFeedbackImages([imageFile(GIF_BYTES, 'foto.jpg')], LIMITS)).rejects.toMatchObject({
      code: 'UNSUPPORTED_FORMAT',
    });
  });

  it('acceptsJpegAndPngByContentAndReencodesThemAsJpeg', async () => {
    const [fromJpeg, fromPng] = await prepareFeedbackImages([imageFile(JPEG_BYTES), imageFile(PNG_BYTES, 'x.png', 'image/png')], LIMITS);

    expect(fromJpeg.type).toBe('image/jpeg');
    expect(fromPng.type).toBe('image/jpeg');
  });

  it('stripsExifByRedrawing', async () => {
    const [prepared] = await prepareFeedbackImages([imageFile(JPEG_WITH_EXIF_BYTES)], LIMITS);
    const bytes = await bytesOf(prepared);

    expect(Array.from(bytes)).toEqual(encodedBytes);
    expect(new TextDecoder().decode(bytes)).not.toContain('Exif');
  });

  it('downscalesLongSideTo2048', async () => {
    await prepareFeedbackImages([imageFile(JPEG_BYTES)], LIMITS);

    expect(encodedSizes).toEqual([{ width: 2048, height: 1536 }]);
    expect(targetSizeWithin(1000, 800)).toEqual({ width: 1000, height: 800 });
    expect(targetSizeWithin(800, 4000)).toEqual({ width: 410, height: 2048 });
  });

  it('rejectsMoreThanThreeImages', async () => {
    const files = [1, 2, 3, 4].map(() => imageFile(JPEG_BYTES));

    await expect(prepareFeedbackImages(files, LIMITS)).rejects.toMatchObject({ code: 'TOO_MANY_IMAGES' });
  });

  it('rejectsTotalOverLimit', async () => {
    const files = [imageFile(JPEG_BYTES), imageFile(JPEG_BYTES)];

    await expect(prepareFeedbackImages(files, { ...LIMITS, maxImageBytes: 12, maxTotalBytes: 15 })).rejects.toMatchObject({
      code: 'TOTAL_TOO_LARGE',
    });
  });
});
