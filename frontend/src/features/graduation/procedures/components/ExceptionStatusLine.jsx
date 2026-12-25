import { CircleCheck, CircleX, Clock, TriangleAlert } from 'lucide-react';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { formatFullDate } from '@/features/graduation/certificate-exceptions/lib/certificateExceptions';

const LINE_CLASS = 'flex flex-wrap items-center gap-1.5 text-size-14';

function rejectedTextOf(decisionReason) {
  const motive = decisionReason ? ` Motivo: «${decisionReason}»` : '';
  return `Dirección rechazó tu pedido.${motive}`;
}

function statusContentOf(state, exception) {
  switch (state) {
    case 'pending':
      return {
        Icon: Clock,
        tone: 'text-ink-soft',
        text: `Tu pedido de excepción está pendiente: lo revisa Dirección y te avisamos. Pedido el ${formatFullDate(exception.requestedAt)}.`,
      };
    case 'approved':
      return {
        Icon: CircleCheck,
        tone: 'font-semibold text-success',
        text: `Excepción aprobada hasta el ${formatFullDate(exception.validUntil)}. Podés generar la constancia una vez.`,
      };
    case 'rejected':
      return { Icon: CircleX, tone: 'font-semibold text-danger', text: rejectedTextOf(exception.decisionReason) };
    case 'expired':
      return {
        Icon: TriangleAlert,
        tone: 'font-semibold text-warning',
        text: `Tu excepción venció el ${formatFullDate(exception.validUntil)}.`,
      };
    case 'used':
      return { Icon: TriangleAlert, tone: 'font-semibold text-warning', text: 'Ya usaste tu excepción para generar la constancia.' };
    default:
      return null;
  }
}

export function ExceptionStatusLine({ state, exception, statusRef, onRetry }) {
  if (state === 'loading') return <Skeleton className="h-3.5 w-3/5" />;
  if (state === 'error') {
    return (
      <span className={`${LINE_CLASS} font-semibold text-warning`}>
        <TriangleAlert aria-hidden="true" className="size-3.5 shrink-0" />
        No pudimos revisar si podés pedir una excepción.
        <Button variant="text" size="inline" className="font-semibold" onClick={onRetry}>
          Reintentar
        </Button>
      </span>
    );
  }
  const content = statusContentOf(state, exception);
  if (!content) return null;
  const { Icon, tone, text } = content;
  return (
    <span ref={statusRef} role="status" tabIndex={-1} className={`${LINE_CLASS} ${tone}`}>
      <Icon aria-hidden="true" className="size-3.5 shrink-0" />
      <span>{text}</span>
    </span>
  );
}
