export const FEEDBACK_IMAGE_MAX_SIDE = 2048;
const FEEDBACK_IMAGE_JPEG_QUALITY = 0.8;
const SIGNATURE_BYTES = 8;

const SIGNATURES = [
  { mimeType: 'image/jpeg', bytes: [0xff, 0xd8, 0xff] },
  { mimeType: 'image/png', bytes: [0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a] },
];

export class FeedbackImageError extends Error {
  constructor(code) {
    super(code);
    this.code = code;
  }
}

function matchesSignature(bytes, signature) {
  return signature.bytes.every((byte, index) => bytes[index] === byte);
}

async function mimeTypeOfContent(file) {
  const bytes = new Uint8Array(await file.slice(0, SIGNATURE_BYTES).arrayBuffer());
  return SIGNATURES.find((signature) => matchesSignature(bytes, signature))?.mimeType ?? null;
}

function assertWithinLimits(files, { maxImages, maxImageBytes, maxTotalBytes }) {
  if (files.length > maxImages) throw new FeedbackImageError('TOO_MANY_IMAGES');
  if (files.some((file) => file.size > maxImageBytes)) throw new FeedbackImageError('IMAGE_TOO_LARGE');
  const totalBytes = files.reduce((sum, file) => sum + file.size, 0);
  if (totalBytes > maxTotalBytes) throw new FeedbackImageError('TOTAL_TOO_LARGE');
}

export function targetSizeWithin(width, height, maxSide = FEEDBACK_IMAGE_MAX_SIDE) {
  const longSide = Math.max(width, height);
  if (longSide <= maxSide) return { width, height };
  const scale = maxSide / longSide;
  return { width: Math.round(width * scale), height: Math.round(height * scale) };
}

async function decodeBitmap(file) {
  try {
    return await createImageBitmap(file);
  } catch {
    throw new FeedbackImageError('UNSUPPORTED_FORMAT');
  }
}

function hasTransparency(context, { width, height }) {
  const { data } = context.getImageData(0, 0, width, height);
  return data.some((_, index) => index % 4 === 3 && data[index] < 255);
}

function encodeCanvas(canvas, mimeType) {
  return new Promise((resolve, reject) => {
    canvas.toBlob((blob) => (blob ? resolve(blob) : reject(new FeedbackImageError('ENCODING_FAILED'))), mimeType, FEEDBACK_IMAGE_JPEG_QUALITY);
  });
}

async function redrawAsCleanImage(file, sourceMimeType, index) {
  const bitmap = await decodeBitmap(file);
  const size = targetSizeWithin(bitmap.width, bitmap.height);
  const canvas = document.createElement('canvas');
  canvas.width = size.width;
  canvas.height = size.height;
  const context = canvas.getContext('2d');
  context.drawImage(bitmap, 0, 0, size.width, size.height);
  bitmap.close?.();
  const keepsAlpha = sourceMimeType === 'image/png' && hasTransparency(context, size);
  const mimeType = keepsAlpha ? 'image/png' : 'image/jpeg';
  const blob = await encodeCanvas(canvas, mimeType);
  const extension = keepsAlpha ? 'png' : 'jpg';
  return new File([blob], `feedback-imagen-${index + 1}.${extension}`, { type: mimeType });
}

async function prepareFeedbackImage(file, index) {
  const sourceMimeType = await mimeTypeOfContent(file);
  if (!sourceMimeType) throw new FeedbackImageError('UNSUPPORTED_FORMAT');
  return redrawAsCleanImage(file, sourceMimeType, index);
}

export async function prepareFeedbackImages(files, limits) {
  assertWithinLimits(files, limits);
  return Promise.all(files.map(prepareFeedbackImage));
}
