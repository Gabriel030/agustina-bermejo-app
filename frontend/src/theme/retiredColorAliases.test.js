import { describe, expect, it } from 'vitest';

const sources = import.meta.glob(
  ['/src/**/*.{js,jsx,css}', '!/src/**/*.test.{js,jsx}', '!/src/theme/retiredColorAliases.test.js'],
  { query: '?raw', import: 'default', eager: true },
);

const RETIRED_COLOR_ALIAS =
  /(?<![\w-])(?:bg|text|border|border-[trblxy]|ring|ring-offset|outline|from|to|via|divide|fill|stroke|decoration|placeholder|shadow|caret|accent)-(?:brand|accent|destructive|secondary|muted-foreground|accent-foreground|destructive-foreground|secondary-foreground)(?![\w-])|--color-(?:brand|accent|destructive|secondary)(?:-foreground)?(?![\w-])/;

describe('retired color aliases', () => {
  it('flags the retired utilities and leaves the consolidated ones alone', () => {
    expect(RETIRED_COLOR_ALIAS.test('<div className="bg-brand">')).toBe(true);
    expect(RETIRED_COLOR_ALIAS.test('hover:text-destructive')).toBe(true);
    expect(RETIRED_COLOR_ALIAS.test('text-muted-foreground')).toBe(true);
    expect(RETIRED_COLOR_ALIAS.test('bg-accent-soft text-primary text-(--accent)')).toBe(false);
    expect(RETIRED_COLOR_ALIAS.test('text-ink-faint bg-neutral-bg text-danger')).toBe(false);
    expect(RETIRED_COLOR_ALIAS.test('border-t-brand')).toBe(true);
    expect(RETIRED_COLOR_ALIAS.test('border-b-accent')).toBe(true);
    expect(RETIRED_COLOR_ALIAS.test('ring-offset-destructive')).toBe(true);
    expect(RETIRED_COLOR_ALIAS.test('caret-secondary')).toBe(true);
    expect(RETIRED_COLOR_ALIAS.test('accent-brand')).toBe(true);
    expect(RETIRED_COLOR_ALIAS.test('  --color-brand: var(--accent);')).toBe(true);
    expect(RETIRED_COLOR_ALIAS.test('  --color-destructive-foreground: var(--on-accent);')).toBe(true);
    expect(RETIRED_COLOR_ALIAS.test('  --color-accent-soft: var(--accent-soft);')).toBe(false);
    expect(RETIRED_COLOR_ALIAS.test('  --color-accent-ink: var(--accent-ink);')).toBe(false);
    expect(RETIRED_COLOR_ALIAS.test('border-t-danger ring-offset-primary')).toBe(false);
  });

  it('is not used in any source file', () => {
    const offenders = Object.entries(sources)
      .filter(([, content]) => RETIRED_COLOR_ALIAS.test(content))
      .map(([path]) => path);

    expect(offenders).toEqual([]);
  });
});
