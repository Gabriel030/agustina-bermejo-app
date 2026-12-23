const BYTES_PER_MEGABYTE = 1024 * 1024;

function megabytes(bytes) {
  return Math.round(bytes / BYTES_PER_MEGABYTE);
}

const MESSAGE_BUILDERS_BY_CODE = {
  TOO_MANY_IMAGES: ({ maxImages }) => `Podés adjuntar hasta ${maxImages} imágenes.`,
  IMAGE_TOO_LARGE: ({ maxImageBytes }) => `Esa imagen supera los ${megabytes(maxImageBytes)} MB. Elegí una más chica.`,
  TOTAL_TOO_LARGE: ({ maxTotalBytes }) => `Las imágenes juntas superan los ${megabytes(maxTotalBytes)} MB.`,
  UNSUPPORTED_FORMAT: () => 'Formato no admitido. Adjuntá una imagen JPG o PNG.',
  ENCODING_FAILED: () => 'No pudimos preparar la imagen. Probá con otra.',
};

const FALLBACK_MESSAGE = 'No pudimos adjuntar la imagen.';

export function feedbackImageErrorMessage(code, limits) {
  const buildMessage = MESSAGE_BUILDERS_BY_CODE[code];
  return buildMessage ? buildMessage(limits) : FALLBACK_MESSAGE;
}

export const SCREEN_CAPTURE_FAILED_MESSAGE = 'No pudimos sacar la captura de pantalla. Lo escrito sigue acá: podés reintentar o adjuntar una imagen desde tu galería.';
