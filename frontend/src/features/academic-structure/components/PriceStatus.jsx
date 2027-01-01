import { Link } from 'react-router-dom';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { formatDate } from '@/lib/billing';

const FEES = [
  { key: 'tuition', subject: 'La cuota' },
  { key: 'enrollmentFee', subject: 'La matrícula' },
];

function unsettledFees(status) {
  return FEES.map((fee) => ({ ...fee, price: status?.[fee.key] })).filter((fee) => fee.price);
}

export function PriceStatusPill({ status }) {
  const statuses = unsettledFees(status).map((fee) => fee.price.status);
  if (statuses.length === 0) return null;
  if (statuses.some((value) => value === 'REJECTED' || value === 'EXPIRED')) {
    return <StatusPill tone="danger">Sin precio aprobado</StatusPill>;
  }
  if (statuses.includes('PENDING_APPROVAL')) return <StatusPill tone="warning">Precio pendiente</StatusPill>;
  return <StatusPill tone="neutral">Precio aprobado sin vigencia</StatusPill>;
}

function message({ price, subject }, approver, retry) {
  const date = formatDate(price.effectiveFrom);
  if (price.status === 'PENDING_APPROVAL') {
    return approver
      ? { tone: 'warning', title: `${subject} espera tu aprobación`, body: `antes del ${date}.` }
      : { tone: 'warning', title: `${subject} espera aprobación.`, body: `Si el director la aprueba antes del ${date}, rige desde ese día; si no, vence.` };
  }
  if (price.status === 'SCHEDULED') {
    return { tone: 'accent', title: `${subject} ya está aprobada.`, body: `Rige desde el ${date}.` };
  }
  if (price.status === 'REJECTED') {
    const reason = price.rejectionReason ? ` Motivo: «${price.rejectionReason}».` : '';
    return { tone: 'danger', title: `El director rechazó ${subject.toLowerCase()}.`, body: `${reason} ${retry}`.trim() };
  }
  return { tone: 'danger', title: `${subject} venció sin decisión`, body: `el ${date}. ${retry}` };
}

export function PriceStatusNotices({ status, approvalsPath, retry }) {
  const approver = status?.approvalRequired === false && !!approvalsPath;
  return unsettledFees(status).map((fee) => {
    const { tone, title, body } = message(fee, approver, retry);
    return (
      <Notice key={fee.key} tone={tone} title={title} role="status">
        {body}
        {approver && fee.price.status === 'PENDING_APPROVAL' && (
          <Button asChild variant="link" className="ml-2 min-h-11 px-0 md:min-h-0">
            <Link to={approvalsPath}>Revisar</Link>
          </Button>
        )}
      </Notice>
    );
  });
}
