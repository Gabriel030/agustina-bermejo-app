import { describe, expect, it } from 'vitest';
import {
  discardReasonLabel,
  discountTypeLabel,
  feeTypeLabel,
  formatDiscountAmount,
  simulationTitle,
} from './feeSimulatorLabels';

describe('fee simulator labels', () => {
  it('translatesEveryDiscountTypeIntoSpanish', () => {
    expect(discountTypeLabel('SCHOLARSHIP')).toBe('Beca');
    expect(discountTypeLabel('PROMOTION')).toBe('Promoción');
    expect(discountTypeLabel('COHORT_PROMOTION')).toBe('Promoción de cohorte');
    expect(discountTypeLabel('ANNUAL_UPFRONT')).toBe('Pago anual');
    expect(discountTypeLabel('COHORT_ENTRY')).toBe('Descuento de ingreso');
    expect(discountTypeLabel('INDIVIDUAL')).toBe('Descuento individual');
  });

  it('keepsTheRawCodeWhenADiscountTypeIsUnknown', () => {
    expect(discountTypeLabel('UNKNOWN_KIND')).toBe('UNKNOWN_KIND');
  });

  it('explainsWhyADiscountWasDiscardedUsingItsCode', () => {
    expect(discardReasonLabel({ discardCode: 'DISCOUNT_OUTBID_BY_A_BETTER_ONE', discardReason: 'backend text' })).toBe(
      'Otro descuento es más favorable para esta cuota.',
    );
    expect(discardReasonLabel({ discardCode: 'DISCOUNT_NOT_APPLICABLE_TO_INVOICE_TYPE', discardReason: 'backend text' })).toBe(
      'No corresponde a este tipo de cargo.',
    );
    expect(discardReasonLabel({ discardCode: 'DISCOUNT_NOT_SELECTED', discardReason: 'backend text' })).toBe(
      'Se eligió otro descuento equivalente.',
    );
  });

  it('fallsBackToTheBackendReasonWhenTheCodeIsUnknown', () => {
    expect(discardReasonLabel({ discardCode: 'NEW_CODE', discardReason: 'Motivo del servidor' })).toBe('Motivo del servidor');
  });

  it('translatesFeeTypesIntoSpanish', () => {
    expect(feeTypeLabel('MONTHLY_INSTALLMENT')).toBe('Cuota mensual');
    expect(feeTypeLabel('ENROLLMENT_FEE')).toBe('Matrícula');
  });

  it('marksPositiveDiscountAmountsWithAMinusSignAndKeepsZeroPlain', () => {
    expect(formatDiscountAmount({ amount: '8000.00', currency: 'ARS' })).toMatch(/^− \$\s8\.000,00$/);
    expect(formatDiscountAmount({ amount: '0.00', currency: 'ARS' })).toMatch(/^\$\s0,00$/);
  });

  it('titlesTheResultWithThePeriodAndTheStudentName', () => {
    expect(simulationTitle('2027-03', 'Pérez, Lucía')).toBe('Cargos de marzo 2027 · Pérez, Lucía');
    expect(simulationTitle('2027-03', undefined)).toBe('Cargos de marzo 2027');
  });
});
