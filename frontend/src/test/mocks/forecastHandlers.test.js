import { describe, expect, it } from 'vitest';
import { buildForecast } from '@/test/mocks/forecastHandlers';

const forecast = (query = '') => buildForecast(new URLSearchParams(query));
const amountOf = (series, month) => Number(series.find((item) => item.month === month).amount.amount);

describe('forecast mock', () => {
  it('defaults to twelve months from the cutoff month as the ceiling', () => {
    const result = forecast();
    expect(result.months).toHaveLength(12);
    expect(result.months[0]).toBe('2026-12');
    expect(result.partialMonth).toBe('2026-12');
    expect(result.ceiling).toBe(true);
    expect(amountOf(result.layers.projected, '2026-12')).toBe(0);
  });

  it('applies mora once and drops compounded by month', () => {
    const ceiling = forecast();
    const adjusted = forecast('moraPercent=10&dropPercent=5');
    expect(adjusted.ceiling).toBe(false);
    expect(amountOf(adjusted.layers.projected, '2027-01')).toBeCloseTo(amountOf(ceiling.layers.projected, '2027-01') * 0.9 * 0.95, 0);
    expect(amountOf(adjusted.layers.paid, '2026-12')).toBe(amountOf(ceiling.layers.paid, '2026-12'));
  });

  it('ranks offers by projected amount and narrows them to the requested program', () => {
    expect(forecast().byOffer.map((offer) => offer.offerId)).toEqual([12, 14, 15, 7, 9]);
    expect(forecast('programId=14').byOffer.map((offer) => offer.name)).toEqual(['Logística y Transporte']);
  });

  it('never adds the possibles to the total', () => {
    const result = forecast('months=2');
    const layers = [...result.layers.paid, ...result.layers.issued, ...result.layers.projected];
    const sum = layers.reduce((total, item) => total + Number(item.amount.amount), 0);
    expect(Number(result.total.amount)).toBeCloseTo(sum, 2);
    expect(result.possibles[0].total.amount).toBe('3610000.00');
  });
});
