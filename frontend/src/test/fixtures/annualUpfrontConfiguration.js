export function annualDiscountDefinition(overrides = {}) {
  return {
    id: 21,
    name: 'Pago anual 2027',
    discountType: 'ANNUAL_UPFRONT',
    applicableInvoiceType: 'ANNUAL_UPFRONT',
    calculation: { type: 'PROPORTIONAL', ratePercent: 12 },
    installmentsTotal: null,
    availableFrom: '2026-10-01',
    availableUntil: null,
    capPerInvoice: null,
    priority: 1,
    programId: 12,
    programCohortId: null,
    courseId: null,
    enrollmentWindowFrom: null,
    enrollmentWindowTo: null,
    quota: null,
    status: 'ACTIVE',
    closedAt: null,
    closedById: null,
    closureReason: null,
    authorizationRequestId: null,
    createdAt: '2026-10-01T10:00:00Z',
    createdById: 1,
    directPublication: true,
    ...overrides,
  };
}

export function annualSettingsVersion(overrides = {}) {
  return {
    id: 5,
    status: 'EFFECTIVE',
    changeReason: 'Fecha inicial',
    decisionReason: 'Publicación directa',
    decidedById: 1,
    decidedByName: 'Dirección',
    directPublication: true,
    effectiveFrom: '2026-10-01',
    proposedById: 1,
    proposedByName: 'Dirección',
    values: { requestDeadline: '2027-02-28', paymentDeadlineHours: 72 },
    ...overrides,
  };
}

export function annualListPrice(overrides = {}) {
  return {
    effectiveOn: '2027-01-01',
    installmentCount: 10,
    listAmount: { amount: '185000.00', currency: 'ARS', negative: false, zero: false },
    finalAmount: { amount: '185000.00', currency: 'ARS', negative: false, zero: false },
    ...overrides,
  };
}

export function annualCurrentTerms(overrides = {}) {
  return {
    version: 'v3',
    versionNumber: 3,
    publishedAt: '2026-11-12T10:00:00Z',
    publishedByName: 'Dirección',
    acceptedCount: 84,
    ...overrides,
  };
}
