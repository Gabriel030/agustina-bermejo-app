import { describe, expect, it } from 'vitest';
import { formatAmount, formatMoney, moneyValue } from '@/lib/utils';

const normalize = (text) => text.replace(/\s/g, ' ');

describe('formatMoney', () => {
  it('formatea pesos con siempre dos decimales', () => {
    expect(normalize(formatMoney({ amount: '48000.00', currency: 'ARS' }))).toBe('$ 48.000');
    expect(normalize(formatMoney({ amount: '52800', currency: 'ARS' }))).toBe('$ 52.800');
    expect(normalize(formatMoney({ amount: '1500.5', currency: 'ARS' }))).toBe('$ 1.500,50');
  });

  it('usa la moneda del dato y no asume pesos', () => {
    expect(normalize(formatMoney({ amount: '120.00', currency: 'USD' }))).toContain('120');
    expect(formatMoney({ amount: '120.00', currency: 'USD' })).toMatch(/US\$|USD/);
  });

  it('devuelve cadena vacía cuando no hay monto', () => {
    expect(formatMoney(null)).toBe('');
    expect(formatMoney(undefined)).toBe('');
  });
});

describe('moneyValue', () => {
  it('convierte el monto a número y trata null como cero', () => {
    expect(moneyValue({ amount: '48000.00', currency: 'ARS' })).toBe(48000);
    expect(moneyValue(null)).toBe(0);
  });
});

describe('formatAmount', () => {
  it('drops the cents when they are zero and keeps two decimals otherwise', () => {
    expect(formatAmount(66276, 'ARS').replace(/\s/g, ' ')).toBe('$ 66.276');
    expect(formatAmount(66276.5, 'ARS').replace(/\s/g, ' ')).toBe('$ 66.276,50');
    expect(formatAmount(0, 'ARS').replace(/\s/g, ' ')).toBe('$ 0');
  });
});

describe('shared money formatter', () => {
  it('omits the decimals when they are zero and keeps the cents otherwise', () => {
    expect(normalize(formatMoney({ amount: '46000.00', currency: 'ARS' }))).toBe('$ 46.000');
    expect(normalize(formatMoney({ amount: '1176000', currency: 'ARS' }))).toBe('$ 1.176.000');
    expect(normalize(formatMoney({ amount: '1500.5', currency: 'ARS' }))).toBe('$ 1.500,50');
    expect(normalize(formatMoney({ amount: '0', currency: 'ARS' }))).toBe('$ 0');
  });

  it('formats a plain number the same way as a money value', () => {
    expect(formatAmount(1500.5, 'ARS')).toBe(formatMoney({ amount: '1500.50', currency: 'ARS' }));
    expect(formatAmount(46000, 'ARS')).toBe(formatMoney({ amount: '46000.00', currency: 'ARS' }));
  });

  it('keeps the sign on negative amounts and trims their zero cents', () => {
    expect(normalize(formatAmount(-46000, 'ARS'))).toBe('-$ 46.000');
    expect(normalize(formatAmount(-1500.5, 'ARS'))).toBe('-$ 1.500,50');
  });

  it('rounds to cents before deciding whether to show them', () => {
    expect(normalize(formatAmount(10.004, 'ARS'))).toBe('$ 10');
    expect(normalize(formatAmount(10.006, 'ARS'))).toBe('$ 10,01');
  });
});
