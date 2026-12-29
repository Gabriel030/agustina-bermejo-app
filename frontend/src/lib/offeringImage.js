import { API_BASE_URL } from '@/api/client';

export const OFFERING_IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/webp'];
const SOURCE_MAX_BYTES = 25 * 1024 * 1024;
const MAX_BYTES = 5 * 1024 * 1024;
const ASPECT = 16 / 9;
const MAX_WIDTH = 1600;
const MIN_WIDTH = 320;
const MIN_HEIGHT = 180;
const QUALITIES = [0.85, 0.7, 0.55];

export class OfferingImageError extends Error {
  constructor(code) {
    super(code);
    this.code = code;
  }
}

export function offeringImageSrc(imageUrl) {
  return imageUrl ? `${API_BASE_URL}${imageUrl}` : null;
}

export function validateOfferingImage(file) {
  if (!file || !OFFERING_IMAGE_TYPES.includes(file.type)) return 'UNSUPPORTED_FORMAT';
  if (file.size > SOURCE_MAX_BYTES) return 'TOO_LARGE';
  return null;
}

export function coverCrop(width, height) {
  const cropWidth = Math.min(width, height * ASPECT);
  const cropHeight = cropWidth / ASPECT;
  return { sx: (width - cropWidth) / 2, sy: (height - cropHeight) / 2, width: cropWidth, height: cropHeight };
}

export async function processOfferingImage(file) {
  const invalid = validateOfferingImage(file);
  if (invalid) throw new OfferingImageError(invalid);
  const image = await createImageBitmap(file, { imageOrientation: 'from-image' }).catch(() => {
    throw new OfferingImageError('UNSUPPORTED_FORMAT');
  });
  const crop = coverCrop(image.width, image.height);
  if (crop.width < MIN_WIDTH || crop.height < MIN_HEIGHT) throw new OfferingImageError('TOO_SMALL');
  const canvas = document.createElement('canvas');
  canvas.width = Math.round(Math.min(MAX_WIDTH, crop.width));
  canvas.height = Math.round(canvas.width / ASPECT);
  const context = canvas.getContext('2d');
  context.fillStyle = 'white';
  context.fillRect(0, 0, canvas.width, canvas.height);
  context.imageSmoothingQuality = 'high';
  context.drawImage(image, crop.sx, crop.sy, crop.width, crop.height, 0, 0, canvas.width, canvas.height);
  image.close?.();
  for (const quality of QUALITIES) {
    const blob = await new Promise((resolve) => canvas.toBlob(resolve, 'image/jpeg', quality));
    if (blob && blob.size <= MAX_BYTES) return new File([blob], 'image.jpg', { type: 'image/jpeg' });
  }
  throw new OfferingImageError('TOO_LARGE');
}
