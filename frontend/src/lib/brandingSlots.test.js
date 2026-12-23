import { describe, expect, it } from 'vitest';
import { BRANDING_SLOTS, MAX_BRANDING_BYTES, validateBrandingFile } from './brandingSlots';

const light = BRANDING_SLOTS.find((slot) => slot.kind === 'LIGHT');
const icon = BRANDING_SLOTS.find((slot) => slot.kind === 'ICON');

function file(type, size = 10) {
  return { type, size };
}

describe('validateBrandingFile', () => {
  it('acceptsSvgPngAndWebpLogos', () => {
    ['image/svg+xml', 'image/png', 'image/webp'].forEach((type) => expect(validateBrandingFile(light, file(type))).toBeNull());
  });

  it('rejectsNonPngIcon', () => {
    expect(validateBrandingFile(icon, file('image/webp'))).toBe('El ícono tiene que ser un PNG.');
  });

  it('rejectsFilesOverOneMegabyte', () => {
    expect(validateBrandingFile(light, file('image/png', MAX_BRANDING_BYTES + 1))).toBe('El archivo pesa más de 1 MB.');
  });

  it('asksForAFileWhenNoneIsChosen', () => {
    expect(validateBrandingFile(light, undefined)).toBe('Elegí un archivo.');
  });
});
