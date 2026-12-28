import { afterEach, describe, expect, it } from 'vitest';
import { buildForecast, resetForecastSnapshots } from '@/test/mocks/forecastHandlers';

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

  it('turns the yearly drop into its monthly equivalent and echoes the new assumptions', () => {
    const result = forecast('dropPercentYear=6&increasePercent=8&increaseFrom=2027-03');
    expect(result.assumptions.yearlyDropPercent).toBe(6);
    expect(result.assumptions.dropPercent).toBeCloseTo(0.5, 1);
    expect(result.assumptions.increasePercent).toBe(8);
    expect(result.assumptions.increaseFrom).toBe('2027-03');
    expect(result.ceiling).toBe(false);
    expect(forecast().assumptions.yearlyDropPercent).toBeNull();
  });

  it('raises the projected months from the increase month on', () => {
    const flat = forecast('increasePercent=10');
    const raised = forecast('increasePercent=10&increaseFrom=2027-03');
    expect(amountOf(raised.layers.projected, '2027-02')).toBe(amountOf(flat.layers.projected, '2027-02'));
    expect(amountOf(raised.layers.projected, '2027-03')).toBeCloseTo(amountOf(flat.layers.projected, '2027-03') * 1.1, 0);
  });

  it('reports who stops paying, only for the whole scope', () => {
    expect(forecast().endings).toEqual({ people: 38, monthlyAmount: { amount: '3420000.00', currency: 'ARS' }, firstMonth: '2027-08' });
    expect(forecast('programId=14').endings.people).toBe(0);
    expect(forecast('programId=14').endings.firstMonth).toBeNull();
  });

  it('gives every offer its students and the change against the previous twelve months, null without history', () => {
    const [first] = forecast().byOffer;
    expect(first.activeStudents).toBe(42);
    expect(first.enrollmentFeePaidStudents).toBe(40);
    expect(first.previousTwelveMonthsPaid.amount).toBe('38000000.00');
    expect(typeof first.changeVsPreviousPercent).toBe('number');
    expect(forecast().byOffer.find((offer) => offer.offerId === 9).changeVsPreviousPercent).toBeNull();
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

describe('forecast snapshots mock', () => {
  const url = 'http://localhost:8080/billing/forecast/snapshots';
  const BASE_BODY = { currency: 'ARS', programId: null, courseId: null, moraPercent: 0, dropPercent: 0, scheduledIncreases: true };
  const postSnapshot = (body) =>
    fetch(url, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ ...BASE_BODY, ...body }) });

  afterEach(() => resetForecastSnapshots());

  it('lists the newest snapshot first and leaves the deviation null when no month closed', async () => {
    const page = await (await fetch(`${url}?currency=ARS`)).json();
    expect(page.items.map((item) => item.id)).toEqual([3, 2, 1]);
    expect(page.totalElements).toBe(3);
    expect(page.items[0].deviation).toBeNull();
    expect(page.items[1].deviation.difference.amount).toBe('-2500000.00');
  });

  it('pages the listing', async () => {
    const page = await (await fetch(`${url}?currency=ARS&page=1&size=2`)).json();
    expect(page.items.map((item) => item.id)).toEqual([1]);
  });

  it('saves a snapshot and refuses a second one for the same scope in the cutoff month', async () => {
    const created = await postSnapshot({ currency: 'ARS', moraPercent: 10 });
    expect(created.status).toBe(201);
    const snapshot = await created.json();
    expect(snapshot.assumptions.moraPercent).toBe(10);
    expect(snapshot.deviation).toBeNull();
    const repeated = await postSnapshot({ currency: 'ARS', moraPercent: 10 });
    expect(repeated.status).toBe(409);
    expect((await repeated.json()).code).toBe('FORECAST_SNAPSHOT_ALREADY_SAVED');
  });

  it('keeps a scoped snapshot apart from the total one', async () => {
    const response = await postSnapshot({ currency: 'ARS', programId: 14 });
    expect(response.status).toBe(409);
    const other = await postSnapshot({ currency: 'ARS', programId: 12 });
    expect(other.status).toBe(201);
  });
});
