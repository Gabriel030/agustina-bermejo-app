import { describe, expect, it } from 'vitest';
import { countActiveFilters, isFilterActive, normalizeRange, rangeError, rangeFilter, textFilter } from './filterState';

const row = (value) => ({ getValue: () => value });

describe('filterState', () => {
  it('treats empty text and empty ranges as inactive', () => {
    expect(isFilterActive(undefined)).toBe(false);
    expect(isFilterActive('  ')).toBe(false);
    expect(isFilterActive({ from: '', to: '' })).toBe(false);
  });

  it('treats text, ranges with one bound and selections as active', () => {
    expect(isFilterActive('ana')).toBe(true);
    expect(isFilterActive({ from: '10', to: '' })).toBe(true);
    expect(isFilterActive(['A'])).toBe(true);
  });

  it('counts only the active column filters', () => {
    expect(countActiveFilters([{ id: 'a', value: ['X'] }, { id: 'b', value: '' }, { id: 'c', value: { from: '1', to: '' } }])).toBe(2);
    expect(countActiveFilters(undefined)).toBe(0);
  });

  it('reports an error when the lower bound exceeds the upper bound', () => {
    expect(rangeError('amount', { from: '500', to: '100' })).toMatch(/Desde/);
    expect(rangeError('date', { from: '2026-12-31', to: '2026-01-01' })).toMatch(/fecha/);
    expect(rangeError('amount', { from: '100', to: '500' })).toBeNull();
    expect(rangeError('amount', { from: '100', to: '' })).toBeNull();
  });

  it('compares amounts numerically and not as text', () => {
    expect(rangeError('amount', { from: '9', to: '10' })).toBeNull();
  });

  it('drops an empty range when normalizing', () => {
    expect(normalizeRange({ from: '', to: '' })).toBeUndefined();
    expect(normalizeRange({ from: '5', to: '' })).toEqual({ from: '5', to: '' });
  });

  it('filters rows by a case insensitive text match', () => {
    expect(textFilter(row('Lautaro Medina'), 'name', 'MEDI')).toBe(true);
    expect(textFilter(row('Lautaro Medina'), 'name', 'xyz')).toBe(false);
    expect(textFilter(row('Lautaro'), 'name', '')).toBe(true);
  });

  it('filters numeric and date rows by range', () => {
    expect(rangeFilter(row(300), 'cost', { from: '100', to: '500' })).toBe(true);
    expect(rangeFilter(row(600), 'cost', { from: '100', to: '500' })).toBe(false);
    expect(rangeFilter(row('2026-12-05'), 'date', { from: '2026-12-01', to: '' })).toBe(true);
    expect(rangeFilter(row('2026-11-30'), 'date', { from: '2026-12-01', to: '' })).toBe(false);
    expect(rangeFilter(row(null), 'cost', { from: '1', to: '' })).toBe(false);
  });
});
