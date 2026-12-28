import { describe, expect, it } from 'vitest';
import { buildForecast } from '@/test/mocks/forecastHandlers';
import { changeOf, endingsOf, hasAnyAmount, horizonMonthsOf, increaseSentence, layerRowsOf, layerTotal, percentError, possibleRowsOf, presetAssumptions, scenarioLabel } from './forecastView';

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

const NOW = new Date(2026, 11, 24);

it('given a date, when the horizon is built, then it lists twelve months from the current one', () => {
  const months = horizonMonthsOf(NOW);
  expect(months).toHaveLength(12);
  expect(months[0]).toBe('2026-12');
  expect(months[3]).toBe('2027-03');
  expect(months[11]).toBe('2027-11');
});

it('given the presets, when they are built, then each fills mora, drops and the increase from March', () => {
  expect(presetAssumptions('base', NOW)).toEqual({ moraPercent: 0, dropPercentYear: 0, increasePercent: 8, increaseFrom: '2027-03' });
  expect(presetAssumptions('pessimistic', NOW)).toEqual({ moraPercent: 8, dropPercentYear: 6, increasePercent: 8, increaseFrom: '2027-03' });
  expect(presetAssumptions('optimistic', NOW)).toEqual({ moraPercent: 0, dropPercentYear: 0, increasePercent: 12, increaseFrom: '2027-03' });
});

it('given the assumptions, when labelled, then a preset reads by name and anything else is custom', () => {
  expect(scenarioLabel(presetAssumptions('base', NOW), NOW)).toBe('Base');
  expect(scenarioLabel(presetAssumptions('pessimistic', NOW), NOW)).toBe('Pesimista');
  expect(scenarioLabel({ ...presetAssumptions('optimistic', NOW), moraPercent: 1 }, NOW)).toBe('a medida');
});

it('given the response assumptions, when the increase is described, then it names percent and month or stays empty', () => {
  expect(increaseSentence({ increasePercent: 8, increaseFrom: '2027-03' })).toBe('Aumento programado: 8 % desde mar 27.');
  expect(increaseSentence({ increasePercent: 0, increaseFrom: null })).toBe('');
});

it('given a change vs the previous months, when read, then null is absent and the sign sets the direction', () => {
  expect(changeOf(null)).toBeNull();
  expect(changeOf(6)).toEqual({ rising: true, text: '6 %' });
  expect(changeOf(-11.5)).toEqual({ rising: false, text: '11,5 %' });
  expect(changeOf(0)).toEqual({ rising: true, text: '0 %' });
});

it('given the endings, when read, then nobody has no caption and people have a monthly loss from their first month', () => {
  expect(endingsOf({ people: 0, monthlyAmount: { amount: '0.00', currency: 'ARS' }, firstMonth: null })).toEqual({ value: 'Nadie', unit: null, caption: null });
  const ending = endingsOf({ people: 38, monthlyAmount: { amount: '3420000.00', currency: 'ARS' }, firstMonth: '2027-08' });
  expect(ending.value).toBe('38');
  expect(ending.unit).toBe('egresan');
  expect(ending.caption).toMatch(/^−.*3\.420\.000.* por mes desde ago 27$/);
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
