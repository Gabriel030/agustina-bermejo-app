import { describe, expect, it } from 'vitest';
import {
  budgetUsage,
  buildEntryParams,
  currentPeriod,
  parseAmount,
  periodLabel,
  periodOptions,
  readPeriod,
  sumBudgets,
  toLimitInput,
} from '@/features/crm/lib/budget';

const money = (amount) => ({ amount, currency: 'ARS' });
const budget = { limit: money('1000.00'), consumed: money('400.00'), reserved: money('200.00'), exceeded: money('100.00') };

describe('budget helpers', () => {
  it('parses amounts typed with Argentine separators', () => {
    expect(parseAmount('1.200.000,50')).toBe('1200000.50');
    expect(parseAmount('$ 1200000')).toBe('1200000.00');
    expect(parseAmount('1500,5')).toBe('1500.50');
  });

  it('rejects empty, zero, negative and malformed amounts', () => {
    ['', '0', '0,00', '-5', 'abc', '10,123', '1,2,3'].forEach((raw) => expect(parseAmount(raw)).toBeNull());
  });

  it('shows the current limit with a comma for the cents', () => {
    expect(toLimitInput(money('1500000.50'))).toBe('1500000,5');
    expect(toLimitInput(null)).toBe('');
  });

  it('computes the quarter of a date and labels it', () => {
    expect(currentPeriod(new Date(2026, 11, 14))).toEqual({ year: 2026, quarter: 4 });
    expect(currentPeriod(new Date(2027, 0, 1))).toEqual({ year: 2027, quarter: 1 });
    expect(periodLabel({ year: 2026, quarter: 4 })).toBe('Oct a dic 2026');
  });

  it('reads a valid period from the address and falls back otherwise', () => {
    const fallback = { year: 2026, quarter: 4 };
    expect(readPeriod(new URLSearchParams('year=2027&quarter=2'), fallback)).toEqual({ year: 2027, quarter: 2 });
    expect(readPeriod(new URLSearchParams('year=2027&quarter=9'), fallback)).toEqual(fallback);
    expect(readPeriod(new URLSearchParams('year=abc&quarter=1'), fallback)).toEqual(fallback);
    expect(readPeriod(new URLSearchParams(''), fallback)).toEqual(fallback);
  });

  it('lists periods newest first including the current and next year', () => {
    const options = periodOptions([2025], { year: 2026, quarter: 4 });
    expect(options[0]).toEqual({ year: 2027, quarter: 4 });
    expect(options.at(-1)).toEqual({ year: 2025, quarter: 1 });
    expect(options).toHaveLength(12);
  });

  it('computes the usage shares over the widest of the limit and the committed amount', () => {
    const usage = budgetUsage(budget);
    expect(usage.percent).toBe(60);
    expect(usage.consumedShare).toBeCloseTo(40);
    expect(usage.reservedShare).toBeCloseTo(20);
    expect(usage.exceededShare).toBeCloseTo(10);
  });

  it('widens the bar when the committed amount passes the limit', () => {
    const usage = budgetUsage({ ...budget, consumed: money('1200.00') });
    expect(usage.consumedShare + usage.reservedShare + usage.exceededShare).toBeCloseTo(100);
  });

  it('adds up the budgets of a period', () => {
    const totals = sumBudgets([budget, budget]);
    expect(totals).toMatchObject({ limit: 2000, consumed: 800, reserved: 400, exceeded: 200, count: 2, consumedPercent: 40 });
  });

  it('turns a single exception choice into a boolean and ignores both', () => {
    const grid = (values) => ({ columnFilters: [{ id: 'exception', value: values }] });
    expect(buildEntryParams(grid(['true'])).exception).toBe(true);
    expect(buildEntryParams(grid(['false'])).exception).toBe(false);
    expect(buildEntryParams(grid(['true', 'false'])).exception).toBeUndefined();
  });
});
