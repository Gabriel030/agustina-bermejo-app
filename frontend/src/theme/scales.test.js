import { describe, expect, it } from 'vitest';
import tokensCss from './tokens.css?raw';
import indexCss from '../index.css?raw';

const DURATION_SCALE_MS = [120, 200, 300];
const FONT_FLOOR_PX = 12;
const LEGACY_SUB_FLOOR_TEXT_SIZES = ['--text-size-10', '--text-size-10-5', '--text-size-11', '--text-size-11-5'];

function toMilliseconds(value, unit) {
  return unit === 's' ? Number(value) * 1000 : Number(value);
}

function themeBlock(css) {
  const start = css.indexOf('@theme inline {');
  const open = css.indexOf('{', start);
  return css.slice(open + 1, css.indexOf('\n}', open));
}

describe('token scales', () => {
  it('durationTokensStayOnTheScale', () => {
    const durations = [...tokensCss.matchAll(/(--dur-[\w-]+)\s*:\s*([\d.]+)(ms|s)\s*;/g)];
    expect(durations.map((match) => match[1]).sort()).toEqual(['--dur-base', '--dur-fast', '--dur-slow']);
    const off = durations.filter((match) => !DURATION_SCALE_MS.includes(toMilliseconds(match[2], match[3])));
    expect(off.map((match) => match[0])).toEqual([]);
  });

  it('noTimeLiteralInTokensFallsOutsideTheScale', () => {
    const withoutStaggerStep = tokensCss.replace(/--stagger-step:\s*40ms;/, '');
    const literals = [...withoutStaggerStep.matchAll(/(?<![\w.-])(\d*\.?\d+)(ms|s)\b/g)];
    const off = literals.filter((match) => !DURATION_SCALE_MS.includes(toMilliseconds(match[1], match[2])));
    expect(off.map((match) => match[0])).toEqual([]);
  });

  it('tailwindDurationsPointToTheScaleTokens', () => {
    const durations = [...themeBlock(indexCss).matchAll(/(--duration-[\w-]+)\s*:\s*([^;]+);/g)];
    expect(durations.map((match) => match[1]).sort()).toEqual([
      '--duration-base',
      '--duration-fast',
      '--duration-slow',
    ]);
    const off = durations.filter((match) => !/^var\(--dur-(fast|base|slow)\)$/.test(match[2].trim()));
    expect(off.map((match) => match[0])).toEqual([]);
  });

  it('fontSizeTokensRespectTheTwelvePixelFloor', () => {
    const sizes = [...tokensCss.matchAll(/(--(?:fs|table-head-size)[\w-]*)\s*:\s*([\d.]+)px\s*;/g)];
    expect(sizes.length).toBeGreaterThan(0);
    const below = sizes.filter((match) => Number(match[2]) < FONT_FLOOR_PX);
    expect(below.map((match) => match[0])).toEqual([]);
  });

  it('textSizeUtilitiesBelowTheFloorAreOnlyTheLegacyList', () => {
    const sizes = [...themeBlock(indexCss).matchAll(/(--text-size-[\w-]+)\s*:\s*([\d.]+)px\s*;/g)];
    const below = sizes.filter((match) => Number(match[2]) < FONT_FLOOR_PX).map((match) => match[1]);
    expect(below.filter((name) => !LEGACY_SUB_FLOOR_TEXT_SIZES.includes(name))).toEqual([]);
  });

  it('pageTitleIs24OnMobileAnd28OnDesktop', () => {
    expect(tokensCss).toMatch(/--fs-page-title:\s*24px/);
    expect(tokensCss).toMatch(/min-width:\s*768px\)\s*\{\s*:root\s*\{\s*--fs-page-title:\s*28px/);
    expect(tokensCss).toMatch(/--fs-greeting:\s*36px/);
  });

  it('radiusScaleHasThreeStepsInAscendingOrder', () => {
    const value = (name) => Number(tokensCss.match(new RegExp(`${name}:\\s*([\\d.]+)rem`))[1]);
    expect(value('--r-small')).toBeLessThan(value('--r-medium'));
    expect(value('--r-medium')).toBeLessThan(value('--r-large'));
  });
});
