export const OWN_EXCEPTION_PROCEDURE_TYPE = 'REGULAR_STUDENT_CERTIFICATE';

const PENDING_PAYMENTS_CODE = 'PENDING_PAYMENTS';

const OWN_EXCEPTION_STATE_BY_STATUS = {
  PENDING: 'pending',
  APPROVED: 'approved',
  REJECTED: 'rejected',
  EXPIRED: 'expired',
  CONSUMED: 'used',
};

export const DEBT_LINE_STATES = ['none', 'pending', 'rejected', 'expired', 'used'];

export const REQUESTABLE_STATES = ['none', 'rejected', 'expired', 'used'];

export const isDebtReason = (reason) => reason.code === PENDING_PAYMENTS_CODE;

export function ownExceptionStateOf({ exception, isLoading, isError }) {
  if (isLoading) return 'loading';
  if (isError) return 'error';
  return OWN_EXCEPTION_STATE_BY_STATUS[exception?.status] ?? 'none';
}
