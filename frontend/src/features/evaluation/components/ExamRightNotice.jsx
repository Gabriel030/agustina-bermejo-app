import { Link } from 'react-router-dom';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { formatDate, formatMoney } from '@/lib/billing';
import { isExamRightCharged } from '../lib/examRight';

const CHARGE_EXPLANATIONS = {
  PERIOD_EXPIRED: (examRight) => (examRight.freeUntil ? `El plazo sin costo venció el ${formatDate(examRight.freeUntil)}.` : 'El plazo sin costo ya venció.'),
  NO_LONGER_PAYS_TUITION: () => 'Como ya no pagás cuota, se cobra en cada inscripción a mesa.',
  ALWAYS_CHARGED: () => 'Se cobra en cada inscripción a mesa.',
};

export function ExamRightNotice({ examRight }) {
  if (examRight?.status === 'FREE') {
    return (
      <Notice tone="success" role="status">
        <span>
          <b>Sin costo</b>
          {examRight.freeUntil ? ` si te inscribís hasta el ${formatDate(examRight.freeUntil)}.` : ' por ahora.'}
        </span>
      </Notice>
    );
  }
  if (!isExamRightCharged(examRight)) return null;
  if (!examRight.amount) {
    return (
      <Notice tone="warning" role="status">
        <span>El derecho de examen todavía no tiene precio. Consultá en Administración.</span>
      </Notice>
    );
  }
  return (
    <Notice tone="warning" role="status" title={`Derecho de examen: ${formatMoney(examRight.amount)}`}>
      <span>{CHARGE_EXPLANATIONS[examRight.status](examRight)}</span>
      {examRight.blockedByOverdueDebt && (
        <>
          <span>Tenés deuda vencida. Regularizala para inscribirte.</span>
          <Button asChild variant="outline" className="mt-2 min-h-11 self-start md:min-h-8">
            <Link to="/alumno/pagos">Ir a Pagos</Link>
          </Button>
        </>
      )}
    </Notice>
  );
}
