import { AlertTriangle, Clock } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { formatMoney } from '@/lib/utils';

function vencimientoLegible(obligacion) {
  if (!obligacion?.dueDate) return '';
  const [anio, mes, dia] = String(obligacion.dueDate).split('-');
  return ` (vence el ${dia}/${mes}/${anio})`;
}

function periodoLegible(obligacion) {
  if (!obligacion?.slotCount || obligacion.slotCount < 2) return 'del año lectivo';
  return obligacion.slot === 1 ? 'del 1.er cuatrimestre' : 'del 2.º cuatrimestre';
}

function montoLegible(obligacion) {
  return obligacion?.remainingBalance ? ` de ${formatMoney(obligacion.remainingBalance)}` : '';
}

export function AvisoMatricula({ obligacion, onPagar }) {
  if (obligacion?.status === 'IN_REVIEW') {
    return (
      <Notice tone="warning" role="status" className="flex items-start gap-2">
        <Clock className="mt-0.5 h-4 w-4 shrink-0" />
        <span>Tu comprobante de matrícula está en revisión. Cuando se acredite el pago vas a poder inscribirte.</span>
      </Notice>
    );
  }
  if (obligacion?.status === 'CANCELLED') {
    return (
      <Notice tone="warning" role="alert" className="flex items-start gap-2">
        <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
        <span>La matrícula {periodoLegible(obligacion)} fue anulada. Consultá con la administración para poder inscribirte.</span>
      </Notice>
    );
  }
  return (
    <Notice tone="warning" role="alert" className="flex flex-col gap-2">
      <div className="flex items-start gap-2">
        <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
        <span>
          {`Para inscribirte tenés que pagar la matrícula ${periodoLegible(obligacion)}${montoLegible(obligacion)}${vencimientoLegible(obligacion)}. Pagala y volvé a esta pantalla.`}
        </span>
      </div>
      {obligacion?.invoiceId && onPagar && (
        <Button type="button" variant="primary" size="sm" className="self-start" onClick={() => onPagar(obligacion.invoiceId)}>
          Pagar matrícula
        </Button>
      )}
    </Notice>
  );
}
