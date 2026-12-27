import { Link } from 'react-router-dom';
import { AlertTriangle, CheckCircle2, Clock } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { formatMoney } from '@/lib/billing';
import { registrationBlockKind } from '../lib/registrationBlock';

function longDate(value) {
  const date = new Date(value.length === 10 ? `${value}T00:00:00` : value);
  return new Intl.DateTimeFormat('es-AR', { day: 'numeric', month: 'long', year: 'numeric' }).format(date);
}

function documentsText(count) {
  return count === 1 ? '1 comprobante vencido' : `${count} comprobantes vencidos`;
}

function Amount({ label, money }) {
  const text = formatMoney(money);
  if (!money || text === '-') return null;
  return (
    <div className="mt-1 flex flex-col">
      <span className="text-size-12 text-ink-faint">{label}</span>
      <span className="font-sans text-size-24 font-bold text-ink">{text}</span>
    </div>
  );
}

function NoticeAction({ to, children }) {
  return (
    <Button asChild variant="outline" className="mt-2 min-h-11 self-start md:min-h-8">
      <Link to={to}>{children}</Link>
    </Button>
  );
}

export function RegistrationDebtNotice({ eligibility, isError, onRetry }) {
  if (isError) {
    return (
      <Notice tone="warning" icon={AlertTriangle} title="No pudimos revisar tu deuda" role="alert">
        <span>Probá de nuevo en unos segundos.</span>
        <Button variant="outline" className="mt-2 min-h-11 self-start md:min-h-8" onClick={onRetry}>
          Reintentar
        </Button>
      </Notice>
    );
  }
  const kind = registrationBlockKind(eligibility);
  if (kind === 'DEBT') {
    return (
      <Notice tone="danger" icon={AlertTriangle} title={`No podés inscribirte: tenés ${documentsText(eligibility.overdueDocuments)}`}>
        <Amount label="Monto vencido" money={eligibility.overdueAmount} />
        <span>Regularizá tus pagos para habilitar la inscripción a los llamados.</span>
        <NoticeAction to="/alumno/pagos">Ir a Pagos</NoticeAction>
      </Notice>
    );
  }
  if (kind === 'PAYMENT_UNDER_REVIEW') {
    return (
      <Notice tone="warning" icon={Clock} title="Tu pago está en revisión: se destraba cuando se apruebe">
        <Amount label="Monto pendiente" money={eligibility.overdueAmount} />
        <span>Hasta entonces seguís bloqueado para inscribirte a llamados.</span>
        <NoticeAction to="/alumno/pagos">Ver mis pagos</NoticeAction>
      </Notice>
    );
  }
  if (eligibility?.eligible && eligibility.exceptionExpiresAt) {
    return (
      <Notice tone="success" icon={CheckCircle2} title="Tenés una excepción para inscribirte en este período">
        <span>Vence el {longDate(eligibility.exceptionExpiresAt)}.</span>
      </Notice>
    );
  }
  return null;
}
