export function studentSearchItem(overrides = {}) {
  return {
    id: 9,
    personId: 109,
    nombre: 'Lucía',
    apellido: 'Pérez',
    dni: '40123456',
    email: 'lucia.perez@demo.test',
    username: '40123456',
    emailVerified: true,
    hasAvatar: false,
    onboardingStatus: 'CONFIRMADO',
    status: 'ACTIVE',
    attendanceRisk: 'NONE',
    missingRequiredDocuments: [],
    ...overrides,
  };
}

export function simulationMoney(amount) {
  return { amount, currency: 'ARS' };
}

export function feeSimulationDiscount(overrides = {}) {
  return {
    discountType: 'SCHOLARSHIP',
    name: 'Beca 30 %',
    saving: simulationMoney('21600.00'),
    priority: 1,
    winner: true,
    discardCode: '',
    discardReason: '',
    ...overrides,
  };
}

export function feeSimulationCharge(overrides = {}) {
  return {
    feeType: 'MONTHLY_INSTALLMENT',
    dueDate: '2027-03-10',
    outcome: 'WOULD_BE_ISSUED',
    existingInvoiceId: null,
    listPrice: simulationMoney('80000.00'),
    marketingDiscount: simulationMoney('8000.00'),
    priceWithMarketing: simulationMoney('72000.00'),
    total: simulationMoney('50400.00'),
    rejectionCodes: [],
    earlyPayment: null,
    discounts: [
      feeSimulationDiscount(),
      feeSimulationDiscount({
        discountType: 'COHORT_PROMOTION',
        name: 'Promoción de cohorte 8 %',
        saving: simulationMoney('5760.00'),
        priority: 2,
        winner: false,
        discardCode: 'DISCOUNT_OUTBID_BY_A_BETTER_ONE',
        discardReason: 'Otro descuento es más favorable para esta cuota.',
      }),
      feeSimulationDiscount({
        discountType: 'ANNUAL_UPFRONT',
        name: 'Pago anual 10 %',
        saving: simulationMoney('0.00'),
        priority: 3,
        winner: false,
        discardCode: 'DISCOUNT_NOT_APPLICABLE_TO_INVOICE_TYPE',
        discardReason: 'No corresponde a este tipo de cargo.',
      }),
    ],
    ...overrides,
  };
}

export function feeSimulationFixture(overrides = {}) {
  return {
    period: '2027-03',
    planningDecisionCodes: [],
    charges: [feeSimulationCharge()],
    ...overrides,
  };
}
