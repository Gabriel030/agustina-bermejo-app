import { describe, expect, it } from 'vitest';

const sources = import.meta.glob(
  ['/src/**/*.{js,jsx,css}', '!/src/**/*.test.{js,jsx}', '!/src/theme/retiredRadiusNames.test.js'],
  { query: '?raw', import: 'default', eager: true },
);

const RETIRED_RADIUS =
  /(?<![\w-])(?:[\w-]+:)*rounded(?:-(?:[trblxyse]|tl|tr|bl|br|ss|se|es|ee))?-(?:xl|2xl|md|lg)(?![\w-])|--r(?:adius)?-(?:xl|2xl|md|lg)(?![\w-])/;

describe('retired radius names', () => {
  it('flags retired radius names xl, 2xl, md and lg and leaves the kept names alone', () => {
    expect(RETIRED_RADIUS.test('<div className="rounded-xl">')).toBe(true);
    expect(RETIRED_RADIUS.test('md:rounded-2xl')).toBe(true);
    expect(RETIRED_RADIUS.test('<div className="rounded-md">')).toBe(true);
    expect(RETIRED_RADIUS.test('lg:rounded-lg')).toBe(true);
    expect(RETIRED_RADIUS.test('rounded-b-xl')).toBe(true);
    expect(RETIRED_RADIUS.test('rounded-tl-xl')).toBe(true);
    expect(RETIRED_RADIUS.test('rounded-t-md')).toBe(true);
    expect(RETIRED_RADIUS.test('rounded-r-lg')).toBe(true);
    expect(RETIRED_RADIUS.test('rounded-se-2xl')).toBe(true);
    expect(RETIRED_RADIUS.test('rounded-ss-md')).toBe(true);
    expect(RETIRED_RADIUS.test('lg:rounded-br-2xl')).toBe(true);
    expect(RETIRED_RADIUS.test('rounded-[var(--radius-xl)]')).toBe(true);
    expect(RETIRED_RADIUS.test('rounded-[var(--radius-md)]')).toBe(true);
    expect(RETIRED_RADIUS.test('rounded-[min(var(--radius-lg),10px)]')).toBe(true);
    expect(RETIRED_RADIUS.test('rounded-[min(var(--r-2xl),10px)]')).toBe(true);
    expect(RETIRED_RADIUS.test('rounded-tl-card rounded-ss-control rounded-[var(--radius-card)]')).toBe(false);
    expect(RETIRED_RADIUS.test('rounded-card rounded-control rounded-dialog rounded-full rounded-sm rounded-3xl')).toBe(false);
  });

  it('leaves non-radius classes with md or lg in their name alone', () => {
    expect(RETIRED_RADIUS.test('max-md:flex text-lg shadow-lg grid-cols-md')).toBe(false);
    expect(RETIRED_RADIUS.test('md:rounded-control max-md:rounded-card')).toBe(false);
    expect(RETIRED_RADIUS.test('--row-md --sh-lg --radius-large --radius-medium')).toBe(false);
  });

  it('is not used in any source file', () => {
    const offenders = Object.entries(sources)
      .filter(([, content]) => RETIRED_RADIUS.test(content))
      .map(([path]) => path);

    expect(offenders).toEqual([]);
  });
});
