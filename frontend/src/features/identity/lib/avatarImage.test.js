import { describe, expect, it } from 'vitest';
import {
  AVATAR_MAX_BYTES,
  AVATAR_OUTPUT_SIDE,
  AVATAR_SOURCE_MAX_BYTES,
  clampCropOffset,
  compressUnderLimit,
  computeCropRect,
  outputSideFor,
  validateAvatarSource,
} from './avatarImage';

const blobOf = (size) => ({ size });

describe('validateAvatarSource', () => {
  it('acceptsJpegPngAndWebp', () => {
    for (const type of ['image/jpeg', 'image/png', 'image/webp']) {
      expect(validateAvatarSource({ type, size: 1000 })).toBeNull();
    }
  });

  it('rejectsUnsupportedFormats', () => {
    expect(validateAvatarSource({ type: 'image/gif', size: 1000 })).toBe('UNSUPPORTED_FORMAT');
    expect(validateAvatarSource({ type: '', size: 1000 })).toBe('UNSUPPORTED_FORMAT');
    expect(validateAvatarSource(null)).toBe('UNSUPPORTED_FORMAT');
  });

  it('rejectsSourcesOverTheLimitButAcceptsTheLimitItself', () => {
    expect(validateAvatarSource({ type: 'image/jpeg', size: AVATAR_SOURCE_MAX_BYTES })).toBeNull();
    expect(validateAvatarSource({ type: 'image/jpeg', size: AVATAR_SOURCE_MAX_BYTES + 1 })).toBe('TOO_LARGE');
  });
});

describe('computeCropRect', () => {
  it('centersTheLargestSquareWithoutZoom', () => {
    expect(computeCropRect({ imageWidth: 4000, imageHeight: 3000 })).toEqual({ sx: 500, sy: 0, size: 3000 });
  });

  it('shrinksTheSquareWhenZoomingIn', () => {
    const rect = computeCropRect({ imageWidth: 1000, imageHeight: 1000, zoom: 2 });
    expect(rect).toEqual({ sx: 250, sy: 250, size: 500 });
  });

  it('movesTheWindowOppositeToTheDrag', () => {
    const rect = computeCropRect({ imageWidth: 1000, imageHeight: 1000, zoom: 2, offsetX: 0.25, offsetY: -0.25 });
    expect(rect.sx).toBe(125);
    expect(rect.sy).toBe(375);
  });

  it('neverLeavesTheImage', () => {
    const rect = computeCropRect({ imageWidth: 1000, imageHeight: 1000, zoom: 2, offsetX: 50, offsetY: -50 });
    expect(rect.sx).toBe(0);
    expect(rect.sy).toBe(500);
  });

  it('ignoresZoomBelowOne', () => {
    expect(computeCropRect({ imageWidth: 800, imageHeight: 800, zoom: 0.5 }).size).toBe(800);
  });
});

describe('outputSideFor', () => {
  it('capsAtTheOutputSide', () => {
    expect(outputSideFor(3000)).toBe(AVATAR_OUTPUT_SIDE);
  });

  it('neverUpscalesSmallCrops', () => {
    expect(outputSideFor(300)).toBe(300);
  });
});

describe('compressUnderLimit', () => {
  it('keepsTheFirstEncodingThatFits', async () => {
    const calls = [];
    const encode = async (side, quality) => {
      calls.push([side, quality]);
      return blobOf(1000);
    };
    const result = await compressUnderLimit(encode, 512);
    expect(result).toMatchObject({ side: 512, quality: 0.9 });
    expect(calls).toHaveLength(1);
  });

  it('lowersQualityBeforeShrinkingTheSide', async () => {
    const encode = async (side, quality) => blobOf(quality > 0.7 ? AVATAR_MAX_BYTES + 1 : 100);
    const result = await compressUnderLimit(encode, 512);
    expect(result).toMatchObject({ side: 512, quality: 0.7 });
  });

  it('shrinksTheSideWhenNoQualityFits', async () => {
    const encode = async (side) => blobOf(side > 400 ? AVATAR_MAX_BYTES + 1 : 100);
    const result = await compressUnderLimit(encode, 512);
    expect(result.side).toBe(327);
    expect(result.quality).toBe(0.9);
  });

  it('failsWhenNothingFitsDownToTheMinimumSide', async () => {
    const encode = async () => blobOf(AVATAR_MAX_BYTES + 1);
    await expect(compressUnderLimit(encode, 512)).rejects.toMatchObject({ code: 'TOO_LARGE' });
  });

  it('acceptsAnEncodingExactlyAtTheLimit', async () => {
    const result = await compressUnderLimit(async () => blobOf(AVATAR_MAX_BYTES), 512);
    expect(result.side).toBe(512);
  });
});

describe('clampCropOffset', () => {
  it('keepsOffsetsInsideTheImage', () => {
    const clamped = clampCropOffset({ imageWidth: 1000, imageHeight: 1000, zoom: 2, offsetX: 9, offsetY: -9 });
    expect(clamped).toEqual({ offsetX: 0.5, offsetY: -0.5 });
  });

  it('allowsNoMovementAlongTheShortAxisWithoutZoom', () => {
    const clamped = clampCropOffset({ imageWidth: 1000, imageHeight: 500, zoom: 1, offsetX: 0.9, offsetY: 0.3 });
    expect(clamped.offsetY).toBe(0);
    expect(clamped.offsetX).toBe(0.5);
  });
});
