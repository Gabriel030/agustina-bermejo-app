import { describe, expect, it } from 'vitest';

const sources = import.meta.glob(
  ['/src/**/*.{js,jsx,css}', '!/src/**/*.test.{js,jsx}', '!/src/theme/retiredColorAliases.test.js'],
  { query: '?raw', import: 'default', eager: true },
);

const RETIRED_COLOR_ALIAS =
  /(?<![\w-])(?:bg|text|border|ring|outline|from|to|via|divide|fill|stroke|decoration|placeholder|shadow)-(?:brand|accent|destructive|secondary|muted-foreground|accent-foreground|destructive-foreground|secondary-foreground)(?![\w-])/;

describe('retired color aliases', () => {
  it('flags the retired utilities and leaves the consolidated ones alone', () => {
    expect(RETIRED_COLOR_ALIAS.test('<div className="bg-brand">')).toBe(true);
    expect(RETIRED_COLOR_ALIAS.test('hover:text-destructive')).toBe(true);
    expect(RETIRED_COLOR_ALIAS.test('text-muted-foreground')).toBe(true);
    expect(RETIRED_COLOR_ALIAS.test('bg-accent-soft text-primary text-(--accent)')).toBe(false);
    expect(RETIRED_COLOR_ALIAS.test('text-ink-faint bg-neutral-bg text-danger')).toBe(false);
  });

  it('is not used in any source file', () => {
    const offenders = Object.entries(sources)
      .filter(([, content]) => RETIRED_COLOR_ALIAS.test(content))
      .map(([path]) => path);

    expect(offenders).toEqual([]);
  });
});
