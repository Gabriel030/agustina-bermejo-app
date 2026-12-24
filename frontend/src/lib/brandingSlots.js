export const BRANDING_SLOTS = [
  { kind: 'LIGHT', field: 'light', label: 'Logo para fondo claro', hint: 'SVG, PNG o WebP, hasta 1 MB y al menos 120 px de alto.', accept: 'image/svg+xml,image/png,image/webp', required: true },
  { kind: 'DARK', field: 'dark', label: 'Logo para fondo oscuro', hint: 'SVG, PNG o WebP, hasta 1 MB y al menos 120 px de alto.', accept: 'image/svg+xml,image/png,image/webp', required: false },
  { kind: 'ICON', field: 'icon', label: 'Ícono de la app', hint: 'PNG cuadrado de 512 a 1024 px, hasta 1 MB.', accept: 'image/png', required: true },
];

export const MAX_BRANDING_BYTES = 1024 * 1024;

export function validateBrandingFile(slot, file) {
  if (!file) return 'Elegí un archivo.';
  const accepted = slot.accept.split(',');
  if (!accepted.includes(file.type)) {
    return slot.kind === 'ICON' ? 'El ícono tiene que ser un PNG.' : 'El logo tiene que ser SVG, PNG o WebP.';
  }
  if (file.size > MAX_BRANDING_BYTES) return 'El archivo pesa más de 1 MB.';
  return null;
}
