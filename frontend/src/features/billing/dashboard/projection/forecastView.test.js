import { describe, expect, it } from 'vitest';
import { buildForecast } from '@/test/mocks/forecastHandlers';
import { hasAnyAmount, layerRowsOf, layerTotal, percentError, possibleRowsOf, scenarioLabel } from './forecastView';

describe('forecast view', () => {
  it('given the layers, when they are totalled, then each keeps the currency of the forecast', () => {
    const forecast = buildForecast();
    expect(layerTotal(forecast.layers.paid, 'ARS')).toEqual({ amount: '18400000.00', currency: 'ARS' });
    expect(layerTotal(forecast.layers.issued, 'ARS')).toEqual({ amount: '8300000.00', currency: 'ARS' });
  });

  it('given a forecast, when it becomes chart rows, then each month carries its three layers', () => {
    const rows = layerRowsOf(buildForecast(new URLSearchParams('months=2')));
    expect(rows).toHaveLength(2);
    expect(rows[0].label).toBe('dic 26 (parcial)');
    expect(rows[0].paid.amount).toBe('18400000.00');
    expect(rows[1].projected.amount).not.toBe('0.00');
    expect(hasAnyAmount(rows)).toBe(true);
  });

  it('given possibles of the same stage, when grouped, then people and totals add up under one label', () => {
    const rows = possibleRowsOf(buildForecast());
    expect(rows).toEqual([{ label: 'Solicitudes sin pagar', people: 42, total: { amount: '3866000.00', currency: 'ARS' } }]);
  });

  it('given a possible of an unknown stage, when grouped, then it reads as other stages', () => {
    const forecast = { ...buildForecast(), possibles: [{ stage: 'NEW_STAGE', people: 2, monthlyFee: { amount: '10.10', currency: 'ARS' }, total: { amount: '20.20', currency: 'ARS' } }] };
    expect(possibleRowsOf(forecast)).toEqual([{ label: 'Otras etapas', people: 2, total: { amount: '20.20', currency: 'ARS' } }]);
  });

  it('given the assumptions, when labelled, then zero mora and drops read as the ceiling', () => {
    expect(scenarioLabel({ moraPercent: 0, dropPercent: 0 })).toBe('Techo, sin mora ni bajas');
    expect(scenarioLabel({ moraPercent: 10, dropPercent: 2.5 })).toBe('Mora 10 % y bajas 2,5 % por mes');
    expect(scenarioLabel({ moraPercent: 0, dropPercent: 0, scheduledIncreases: false })).toBe('Techo, sin mora ni bajas, sin aumentos programados');
  });

  it('given a percent text, when validated, then only numbers from 0 to 100 pass', () => {
    expect(percentError('')).toBe('Ingresá un porcentaje.');
    expect(percentError('101')).toBe('Tiene que ser un número entre 0 y 100.');
    expect(percentError('-1')).toBe('Tiene que ser un número entre 0 y 100.');
    expect(percentError('abc')).toBe('Tiene que ser un número entre 0 y 100.');
    expect(percentError('1e1')).toBe('Tiene que ser un número entre 0 y 100.');
    expect(percentError('0x10')).toBe('Tiene que ser un número entre 0 y 100.');
    expect(percentError('12,5')).toBeNull();
    expect(percentError('100')).toBeNull();
  });
});
