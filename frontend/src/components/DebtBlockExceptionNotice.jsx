import { AlertTriangle, CheckCircle2, Clock, XCircle } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Notice } from '@/components/Notice';
import { formatDate } from '@/lib/billing';

function debtBlockNoticeOf({ status, blockedByDebt, expiresAt, decisionReason, usage, hasRegistrationNotice }) {
  if (status === 'PENDING') {
    return { tone: 'accent', role: 'status', icon: Clock, title: 'Tu pedido de habilitación está pendiente.', body: 'Lo revisa Dirección y te avisamos cuando lo resuelva.' };
  }
  if (status === 'APPROVED') {
    if (hasRegistrationNotice) return null;
    return {
      tone: 'success',
      role: 'status',
      icon: CheckCircle2,
      title: `Habilitada hasta el ${formatDate(expiresAt)}.`,
      body: `Ya podés ${usage}. Vale para todo el período.`,
    };
  }
  if (status === 'REJECTED') {
    return {
      tone: 'danger',
      role: 'status',
      icon: XCircle,
      title: 'Dirección rechazó tu pedido.',
      body: decisionReason ? `Motivo: «${decisionReason}»` : 'Podés pedir otra habilitación.',
      actionLabel: 'Pedir de nuevo',
    };
  }
  if (status === 'EXPIRED') {
    return {
      tone: 'warning',
      role: 'status',
      icon: AlertTriangle,
      title: 'Tu habilitación venció.',
      body: 'Si todavía tenés cuotas vencidas, podés pedir otra para el próximo período.',
      actionLabel: 'Pedir habilitación',
    };
  }
  if (blockedByDebt) {
    if (hasRegistrationNotice) return { actionLabel: 'Pedir habilitación' };
    return {
      tone: 'danger',
      role: 'alert',
      icon: AlertTriangle,
      title: 'No podés anotarte: tenés cuotas vencidas por encima de lo permitido.',
      body: 'Regularizá tus pagos en Pagos o pedí una habilitación a Dirección para este período.',
      actionLabel: 'Pedir habilitación',
    };
  }
  return null;
}

export function DebtBlockExceptionNotice({ status, blockedByDebt, expiresAt, decisionReason, usage, hasRegistrationNotice = false, onRequest, noticeRef }) {
  const notice = debtBlockNoticeOf({ status, blockedByDebt, expiresAt, decisionReason, usage, hasRegistrationNotice });
  if (!notice) return null;
  return (
    <div className="flex flex-col items-start gap-3">
      {notice.title && (
        <Notice ref={noticeRef} tabIndex={-1} tone={notice.tone} role={notice.role} icon={notice.icon} title={notice.title}>
          {notice.body}
        </Notice>
      )}
      {notice.actionLabel && onRequest && (
        <Button type="button" variant="outline" className="self-start" onClick={onRequest}>
          {notice.actionLabel}
        </Button>
      )}
    </div>
  );
}
