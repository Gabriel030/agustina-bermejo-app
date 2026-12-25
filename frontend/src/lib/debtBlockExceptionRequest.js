const REASON_BY_STATUS = {
  PENDING: 'Tu pedido de habilitación está pendiente de Dirección.',
  REJECTED: 'Dirección rechazó tu pedido de habilitación.',
  EXPIRED: 'Tu habilitación venció.',
};

const DEBT_BLOCKED_REASON = 'Tenés cuotas vencidas por encima de lo permitido.';

export function debtBlockedReasonOf(status, blockedByDebt) {
  if (status === 'APPROVED') return null;
  if (REASON_BY_STATUS[status]) return REASON_BY_STATUS[status];
  return blockedByDebt ? DEBT_BLOCKED_REASON : null;
}
