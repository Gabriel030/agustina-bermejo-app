import { contractList, contractObject } from '@/test/fixtures/fromContract';

export function campaignFixture(patch = {}) {
  return contractObject('/campaigns/{id}', {
    id: 1,
    name: 'Promo Diseño Gráfico Agosto 2027',
    discountDefinitionId: 11,
    kind: 'COHORT_PROMOTION',
    programId: 3,
    programCohortId: 21,
    validFrom: '2027-04-01',
    validTo: '2027-06-30',
    status: 'ACTIVE',
    channels: ['PROSPECT_CARD', 'ACADEMIC_OFFER'],
    ...patch,
  });
}

export function campaignPageFixture(items) {
  return contractObject('/campaigns', { items, page: 0, size: 25, totalElements: items.length });
}

export function discountDefinitionFixture(patch = {}) {
  return contractList('/discount-definitions', [
    {
      id: 11,
      name: 'Promo Diseño Gráfico 15 %',
      discountType: 'COHORT_PROMOTION',
      status: 'ACTIVE',
      applicableInvoiceType: 'MONTHLY_INSTALLMENT',
      calculation: { type: 'PROPORTIONAL', ratePercent: 15 },
      enrollmentWindowFrom: '2027-01-01',
      enrollmentWindowTo: '2027-12-31',
      programId: 3,
      programCohortId: null,
      ...patch,
    },
  ])[0];
}

export function programCohortFixture(patch = {}) {
  return contractList('/programs/{id}/cohorts', [{ id: 21, programId: 3, label: 'Agosto 2027', ...patch }])[0];
}

export function programFixture(patch = {}) {
  return contractList('/programs', [{ id: 3, name: 'Tecnicatura en Diseño Gráfico', ...patch }])[0];
}

export function applicableCampaignFixture(patch = {}) {
  return contractObject('/campaigns/applicable', {
    id: 7,
    name: 'Beca de ingreso 2027',
    kind: 'COHORT_ENTRY',
    programId: 1,
    programCohortId: 1,
    validFrom: '2027-03-01',
    validTo: '2027-04-30',
    estimatedAnnualBenefit: null,
    ...patch,
  });
}

export function programApplicableCampaignsFixture(rows) {
  return contractList('/campaigns/applicable/by-programs', rows);
}
