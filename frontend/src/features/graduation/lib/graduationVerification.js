import { CheckCircle2, Clock, Hourglass, XCircle } from 'lucide-react';

export const GRADUATION_VERIFICATION_TRAY = '/administrativo/egresos-por-verificar';

export const VERIFICATION_STATUS_LABEL = {
  REQUESTED: { label: 'Por verificar', tone: 'warning', icon: Clock },
  ADMIN_VERIFIED: { label: 'En el Director', tone: 'neutral', icon: Hourglass },
  APPROVED: { label: 'Aprobado', tone: 'success', icon: CheckCircle2 },
  REJECTED: { label: 'Rechazado', tone: 'danger', icon: XCircle },
};

export function verificationStatusLabel(status) {
  return VERIFICATION_STATUS_LABEL[status] ?? { label: status, tone: 'neutral' };
}

export function isPendingDebtFailure(error) {
  return error?.code === 'PENDING_DEBT';
}
