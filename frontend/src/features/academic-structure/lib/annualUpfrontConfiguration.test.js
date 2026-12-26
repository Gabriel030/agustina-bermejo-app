import { describe, expect, it } from 'vitest';
import { formatAmount } from '@/lib/utils';
import { annualDiscountDefinition, annualListPrice, annualSettingsVersion } from '@/test/fixtures/annualUpfrontConfiguration';
import {
  annualBaselineOf,
  annualChangeRowsOf,
  annualExampleOf,
  annualFieldErrors,
  annualReasonRequired,
  annualTermsErrorOf,
  annualTimelineOf,
  replacementPayloadOf,
  settingsChangePayloadOf,
  termsPayloadOf,
  toAnnualForm,
} from './annualUpfrontConfiguration';

const TODAY = '2026-12-23';

function baselineWith(overrides = {}) {
  return annualBaselineOf({
    definitions: [annualDiscountDefinition()],
    versions: [annualSettingsVersion()],
    programId: 12,
    ...overrides,
  });
}

describe('annualUpfrontConfiguration', () => {
  it('given a definition of another program, when building the baseline, then there is no annual payment to edit', () => {
    const baseline = annualBaselineOf({ definitions: [annualDiscountDefinition({ programId: 99 })], versions: [], programId: 12 });

    expect(baseline).toBeNull();
  });

  it('given the effective settings version, when building the baseline, then it takes the deadline and the percent of the definition', () => {
    const baseline = baselineWith();

    expect(toAnnualForm(baseline)).toEqual({ enabled: true, percent: '12', deadline: '2027-02-28' });
  });

  it('given a changed percent, when listing the changes, then shows the saved and the new value', () => {
    const baseline = baselineWith();
    const form = { ...toAnnualForm(baseline), percent: '14' };

    expect(annualChangeRowsOf(baseline, form)).toEqual([
      { key: 'annual-percent', label: 'Descuento', today: '12 %', next: '14 %', difference: 'Cambia' },
    ]);
  });

  it('given the switch turned off, when listing the changes, then ignores the deadline and the percent that will not apply', () => {
    const baseline = baselineWith();
    const form = { ...toAnnualForm(baseline), enabled: false, percent: '14', deadline: '2027-03-31' };

    expect(annualChangeRowsOf(baseline, form).map((row) => row.key)).toEqual(['annual-enabled']);
  });

  it('given only the deadline changes, when deciding whether a reason is needed, then no reason is required', () => {
    const baseline = baselineWith();
    const form = { ...toAnnualForm(baseline), deadline: '2027-03-15' };

    expect(annualReasonRequired(baseline, form)).toBe(false);
  });

  it('given a changed percent, when deciding whether a reason is needed, then the reason is required', () => {
    const baseline = baselineWith();

    expect(annualReasonRequired(baseline, { ...toAnnualForm(baseline), percent: '14' })).toBe(true);
  });

  it('given a percent of zero, when validating the form, then asks for a percent from 1 to 100', () => {
    const baseline = baselineWith();

    expect(annualFieldErrors({ ...toAnnualForm(baseline), percent: '0' })).toEqual({ percent: 'El porcentaje va de 1 a 100.' });
  });

  it('given the switch turned off, when validating the form, then the hidden fields are not validated', () => {
    const baseline = baselineWith();

    expect(annualFieldErrors({ ...toAnnualForm(baseline), enabled: false, percent: '', deadline: '' })).toEqual({});
  });

  it('given the list price, when showing the example, then gives the year amounts with the discount applied', () => {
    const example = annualExampleOf({ listPrice: annualListPrice(), percent: 12 });

    expect(example.yearList).toBe(formatAmount(1850000, 'ARS'));
    expect(example.yearWithDiscount).toBe(formatAmount(1628000, 'ARS'));
    expect(example.saving).toBe(formatAmount(222000, 'ARS'));
    expect(example.savingPerInstallment).toBe(formatAmount(22200, 'ARS'));
  });

  it('given a closing timeline with a percent change, when building the events, then shows the close, the new rule and the deadline', () => {
    const baseline = baselineWith();
    const form = { ...toAnnualForm(baseline), percent: '14', deadline: '2027-03-31' };

    expect(annualTimelineOf({ baseline, form, today: TODAY })).toEqual([
      { key: 'close', date: TODAY, label: 'Se cierra la definición actual del pago anual (12 %).' },
      { key: 'open', date: TODAY, label: 'Rige la nueva definición con 14 %.' },
      { key: 'deadline', date: '2027-03-31', label: 'Último día para pedir el pago anual.' },
    ]);
  });

  it('given a changed percent and terms text, when building the events, then shows that a new terms version is published', () => {
    const baseline = baselineWith();
    const form = { ...toAnnualForm(baseline), percent: '14', termsText: 'Texto nuevo de los términos del pago anual para el año.' };

    expect(annualTimelineOf({ baseline, form, today: TODAY })).toContainEqual({
      key: 'terms',
      date: TODAY,
      label: 'Se publica una versión nueva de los términos. Quien aceptó la anterior y todavía no pidió el pago anual tendrá que aceptar la nueva.',
    });
  });

  it('given terms text without a percent change, when validating the terms, then no error and no payload is produced', () => {
    const baseline = baselineWith();
    const form = { ...toAnnualForm(baseline), termsText: 'corto' };

    expect(annualTermsErrorOf({ baseline, form })).toBeUndefined();
    expect(termsPayloadOf({ baseline, form })).toEqual({});
  });

  it('given a changed percent and terms text of 49 characters, when validating the terms, then asks for at least 50 characters', () => {
    const baseline = baselineWith();
    const form = { ...toAnnualForm(baseline), percent: '14', termsText: 'a'.repeat(49) };

    expect(annualTermsErrorOf({ baseline, form })).toBe('Los términos nuevos van de 50 a 20000 caracteres.');
  });

  it('given a changed percent and terms text of exactly 50 characters, when validating the terms, then there is no error', () => {
    const baseline = baselineWith();
    const form = { ...toAnnualForm(baseline), percent: '14', termsText: 'a'.repeat(50) };

    expect(annualTermsErrorOf({ baseline, form })).toBeUndefined();
  });

  it('given a changed percent and blank terms text, when building the payload, then sends no termsText', () => {
    const baseline = baselineWith();
    const form = { ...toAnnualForm(baseline), percent: '14', termsText: '   ' };

    expect(termsPayloadOf({ baseline, form })).toEqual({});
  });

  it('given a changed percent and terms text with spaces around, when building the payload, then sends the trimmed text', () => {
    const baseline = baselineWith();
    const text = 'a'.repeat(50);
    const form = { ...toAnnualForm(baseline), percent: '14', termsText: `  ${text}  ` };

    expect(termsPayloadOf({ baseline, form })).toEqual({ termsText: text });
  });

  it('given only the percent changes, when building the events, then the deadline still shows the saved last day to request', () => {
    const baseline = baselineWith();
    const form = { ...toAnnualForm(baseline), percent: '14' };

    expect(annualTimelineOf({ baseline, form, today: TODAY }).at(-1)).toEqual({
      key: 'deadline',
      date: '2027-02-28',
      label: 'Último día para pedir el pago anual.',
    });
  });

  it('given the deadline emptied, when validating the form, then asks for a date in dd/mm/aaaa format', () => {
    const baseline = baselineWith();

    expect(annualFieldErrors({ ...toAnnualForm(baseline), deadline: '' })).toEqual({ deadline: 'Elegí una fecha con formato dd/mm/aaaa.' });
  });

  it('given a replacement, when building its payload, then carries the rate as ratePercent and keeps the definition identity', () => {
    const baseline = baselineWith();
    const payload = replacementPayloadOf({ baseline, form: { ...toAnnualForm(baseline), percent: '14' }, today: TODAY });

    expect(payload).toMatchObject({
      name: 'Pago anual 2027',
      discountType: 'ANNUAL_UPFRONT',
      applicableInvoiceType: 'ANNUAL_UPFRONT',
      calculation: { type: 'PROPORTIONAL', ratePercent: 14 },
      availableFrom: TODAY,
      programId: 12,
      priority: 1,
    });
  });

  it('given a deadline change, when building the settings payload, then keeps the payment deadline of the effective version', () => {
    const baseline = baselineWith();
    const payload = settingsChangePayloadOf({
      baseline,
      form: { ...toAnnualForm(baseline), deadline: '2027-03-15' },
      reason: '',
      today: TODAY,
    });

    expect(payload).toEqual({
      changeReason: '',
      effectiveFrom: TODAY,
      values: { requestDeadline: '2027-03-15', paymentDeadlineHours: 72 },
    });
  });
});

