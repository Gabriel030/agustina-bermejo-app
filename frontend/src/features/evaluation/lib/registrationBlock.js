export const DEBT_REASON_LABEL = {
  DEBT: 'Bloqueado por deuda',
  PAYMENT_UNDER_REVIEW: 'Pago en revisión',
};

export function registrationBlockKind(eligibility) {
  if (!eligibility || eligibility.eligible !== false || eligibility.blockReason !== 'DEBT') return null;
  return eligibility.paymentUnderReview ? 'PAYMENT_UNDER_REVIEW' : 'DEBT';
}
