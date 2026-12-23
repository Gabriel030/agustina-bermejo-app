const BYTES_PER_KILOBYTE = 1024;
const BYTES_PER_MEGABYTE = BYTES_PER_KILOBYTE * 1024;

export function formatImageSize(bytes) {
  if (bytes < BYTES_PER_MEGABYTE) return `${Math.max(1, Math.round(bytes / BYTES_PER_KILOBYTE))} KB`;
  return `${(bytes / BYTES_PER_MEGABYTE).toFixed(1).replace('.', ',')} MB`;
}
