import { describe, expect, it } from 'vitest';
import {
  appliesToText,
  campaignMoneyText,
  daysUntil,
  definitionWindowText,
  discountValueText,
  isCampaignDefinition,
  segmentOf,
} from '@/features/crm/lib/campaign';

describe('campaign money and discount texts', () => {
  it('shows a monetary discount with two decimals and the currency', () => {
    expect(campaignMoneyText({ amount: '48000', currency: 'ARS' })).toBe('$ 48.000,00');
  });

  it('shows a proportional discount as a percentage of the installment', () => {
    expect(discountValueText({ type: 'PROPORTIONAL', ratePercent: 15 })).toBe('15 %');
  });

  it('shows a nominal discount in pesos', () => {
    expect(discountValueText({ amount: { amount: '12500.5', currency: 'ARS' } })).toBe('$ 12.500,50');
  });

  it('shows a dash when the definition has no calculation', () => {
    expect(discountValueText(null)).toBe('—');
  });

  it('translates the invoice type the discount applies to', () => {
    expect(appliesToText({ applicableInvoiceType: 'MONTHLY_INSTALLMENT' })).toBe('Cuota mensual');
  });
});

describe('campaign definitions', () => {
  it('accepts only active cohort promotions and cohort entries', () => {
    expect(isCampaignDefinition({ discountType: 'COHORT_PROMOTION', status: 'ACTIVE' })).toBe(true);
    expect(isCampaignDefinition({ discountType: 'COHORT_ENTRY', status: 'ACTIVE' })).toBe(true);
  });

  it('rejects scholarships, annual upfront payments and closed definitions', () => {
    expect(isCampaignDefinition({ discountType: 'SCHOLARSHIP', status: 'ACTIVE' })).toBe(false);
    expect(isCampaignDefinition({ discountType: 'ANNUAL_UPFRONT', status: 'ACTIVE' })).toBe(false);
    expect(isCampaignDefinition({ discountType: 'COHORT_PROMOTION', status: 'CLOSED' })).toBe(false);
  });

  it('says that a definition without enrollment window has none', () => {
    expect(definitionWindowText({ enrollmentWindowFrom: null, enrollmentWindowTo: null })).toBe('Sin ventana de inscripción');
  });
});

describe('campaign segments and deadlines', () => {
  it('falls back to all campaigns when the segment is unknown', () => {
    expect(segmentOf('unknown').key).toBe('all');
  });

  it('maps the active segment to its status filter', () => {
    expect(segmentOf('ACTIVE').statuses).toEqual(['ACTIVE']);
  });

  it('counts the days left until the end of the validity', () => {
    expect(daysUntil('2027-03-06', new Date(2027, 0, 25))).toBe(40);
  });

  it('counts zero days on the last day of the validity', () => {
    expect(daysUntil('2027-01-25', new Date(2027, 0, 25))).toBe(0);
  });
});
