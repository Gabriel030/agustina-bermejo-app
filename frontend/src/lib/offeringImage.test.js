import { describe, expect, it } from 'vitest';
import { coverCrop, offeringImageSrc, validateOfferingImage } from './offeringImage';

describe('offeringImage', () => {
  it('cropsATallSourceToSixteenByNineFromTheCenter', () => {
    expect(coverCrop(1600, 1600)).toEqual({ sx: 0, sy: 350, width: 1600, height: 900 });
  });

  it('cropsAWideSourceFromTheCenter', () => {
    expect(coverCrop(2000, 900)).toEqual({ sx: 200, sy: 0, width: 1600, height: 900 });
  });

  it('rejectsUnsupportedFormats', () => {
    expect(validateOfferingImage(new File(['x'], 'a.pdf', { type: 'application/pdf' }))).toBe('UNSUPPORTED_FORMAT');
  });

  it('buildsTheAbsoluteSourceOnlyWhenThereIsAnImage', () => {
    expect(offeringImageSrc('/public/offering-images/a.jpg')).toMatch(/\/public\/offering-images\/a\.jpg$/);
    expect(offeringImageSrc(null)).toBeNull();
  });
});
