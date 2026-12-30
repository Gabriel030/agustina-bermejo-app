const CHARGED_STATUSES = ['PERIOD_EXPIRED', 'NO_LONGER_PAYS_TUITION', 'ALWAYS_CHARGED'];

export function isExamRightCharged(examRight) {
  return CHARGED_STATUSES.includes(examRight?.status);
}

export function examRightBlockReason(examRight) {
  if (!isExamRightCharged(examRight)) return null;
  if (!examRight.amount) return 'Falta el precio';
  if (examRight.blockedByOverdueDebt) return 'Tenés deuda vencida';
  return null;
}
