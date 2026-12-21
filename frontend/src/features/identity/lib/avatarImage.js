export const AVATAR_OUTPUT_SIDE = 512;
export const AVATAR_MIN_SIDE = 64;
export const AVATAR_MAX_BYTES = 5 * 1024 * 1024;
export const AVATAR_SOURCE_MAX_BYTES = 25 * 1024 * 1024;
export const AVATAR_SOURCE_TYPES = ['image/jpeg', 'image/png', 'image/webp'];
export const AVATAR_QUALITIES = [0.9, 0.8, 0.7, 0.6, 0.5, 0.4];
const SIDE_SHRINK_FACTOR = 0.8;

export class AvatarImageError extends Error {
  constructor(code) {
    super(code);
    this.code = code;
  }
}

export function validateAvatarSource(file) {
  if (!file || !AVATAR_SOURCE_TYPES.includes(file.type)) return 'UNSUPPORTED_FORMAT';
  if (file.size > AVATAR_SOURCE_MAX_BYTES) return 'TOO_LARGE';
  return null;
}

export function computeCropRect({ imageWidth, imageHeight, zoom = 1, offsetX = 0, offsetY = 0 }) {
  const base = Math.min(imageWidth, imageHeight);
  const size = base / Math.max(1, zoom);
  const maxX = (imageWidth - size) / 2;
  const maxY = (imageHeight - size) / 2;
  const clamp = (value, limit) => Math.max(-limit, Math.min(limit, value));
  const sx = imageWidth / 2 - size / 2 - clamp(offsetX * size, maxX);
  const sy = imageHeight / 2 - size / 2 - clamp(offsetY * size, maxY);
  return { sx, sy, size };
}

export function clampCropOffset({ imageWidth, imageHeight, zoom = 1, offsetX = 0, offsetY = 0 }) {
  const size = Math.min(imageWidth, imageHeight) / Math.max(1, zoom);
  const limitX = (imageWidth - size) / 2 / size;
  const limitY = (imageHeight - size) / 2 / size;
  return {
    offsetX: Math.max(-limitX, Math.min(limitX, offsetX)),
    offsetY: Math.max(-limitY, Math.min(limitY, offsetY)),
  };
}

export function outputSideFor(cropSize) {
  return Math.max(1, Math.min(AVATAR_OUTPUT_SIDE, Math.round(cropSize)));
}

export async function compressUnderLimit(encode, startSide, maxBytes = AVATAR_MAX_BYTES) {
  let side = startSide;
  while (side >= AVATAR_MIN_SIDE) {
    for (const quality of AVATAR_QUALITIES) {
      const blob = await encode(side, quality);
      if (blob && blob.size <= maxBytes) return { blob, side, quality };
    }
    side = Math.floor(side * SIDE_SHRINK_FACTOR);
  }
  throw new AvatarImageError('TOO_LARGE');
}

async function decodeImage(file) {
  if (typeof createImageBitmap === 'function') {
    const bitmap = await createImageBitmap(file, { imageOrientation: 'from-image' }).catch(() => null);
    if (bitmap) return bitmap;
  }
  const url = URL.createObjectURL(file);
  try {
    const image = new Image();
    image.src = url;
    await image.decode();
    return image;
  } catch {
    throw new AvatarImageError('UNSUPPORTED_FORMAT');
  } finally {
    URL.revokeObjectURL(url);
  }
}

function dimensionsOf(image) {
  return { width: image.naturalWidth ?? image.width, height: image.naturalHeight ?? image.height };
}

export async function processAvatar(file, crop = {}) {
  const invalid = validateAvatarSource(file);
  if (invalid) throw new AvatarImageError(invalid);
  const image = await decodeImage(file);
  const { width, height } = dimensionsOf(image);
  if (Math.min(width, height) < AVATAR_MIN_SIDE) throw new AvatarImageError('TOO_SMALL');
  const rect = computeCropRect({ imageWidth: width, imageHeight: height, ...crop });
  const encode = (side, quality) => {
    const canvas = document.createElement('canvas');
    canvas.width = side;
    canvas.height = side;
    const context = canvas.getContext('2d');
    context.fillStyle = 'white';
    context.fillRect(0, 0, side, side);
    context.imageSmoothingQuality = 'high';
    context.drawImage(image, rect.sx, rect.sy, rect.size, rect.size, 0, 0, side, side);
    return new Promise((resolve) => canvas.toBlob(resolve, 'image/jpeg', quality));
  };
  const result = await compressUnderLimit(encode, outputSideFor(rect.size));
  image.close?.();
  return { file: new File([result.blob], 'avatar.jpg', { type: 'image/jpeg' }), ...result };
}
