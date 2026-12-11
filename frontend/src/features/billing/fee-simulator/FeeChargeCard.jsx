import { Link } from 'react-router-dom';
import { Card } from '@/components/Card';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { formatMoney } from '@/lib/utils';
import { FeeDiscountsTable } from './FeeDiscountsTable';
import { CHARGE_OUTCOME_STATUS, dueDateLabel, feeTypeLabel, formatDiscountAmount, rejectionReasonLabels } from './feeSimulatorLabels';

function ChargeOutcomeNotice({ charge, invoicesPath }) {
  if (charge.outcome === 'ALREADY_ISSUED') {
    return (
      <div className="flex flex-col items-start gap-2 rounded-control bg-neutral-bg p-3">
        <p className="text-sm text-ink">Ya existe una factura para este cargo.</p>
        <Button asChild variant="outline" size="sm" className="min-h-11 md:min-h-0">
          <Link to={invoicesPath}>Ver las cuotas del alumno</Link>
        </Button>
      </div>
    );
  }
  if (charge.outcome === 'REJECTED') {
    return (
      <ul className="flex list-none flex-col gap-1 rounded-control bg-tone-danger-bg p-3 text-sm text-tone-danger-fg">
        {rejectionReasonLabels(charge.rejectionCodes).map((reason) => (
          <li key={reason}>{reason}</li>
        ))}
      </ul>
    );
  }
  return null;
}

export function FeeChargeCard({ charge, invoicesPath }) {
  const outcome = CHARGE_OUTCOME_STATUS[charge.outcome] ?? { label: charge.outcome, tone: 'neutral' };
  if (charge.outcome === 'NO_PRICE') {
    return (
      <Card className="flex flex-col gap-4 p-4 md:p-5">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div className="flex min-w-0 flex-col gap-0.5">
            <h3 className="font-heading text-size-15 font-semibold text-ink">{feeTypeLabel(charge.feeType)}</h3>
            <span className="text-xs text-ink-faint">{dueDateLabel(charge.dueDate)}</span>
          </div>
          <StatusPill tone={outcome.tone}>{outcome.label}</StatusPill>
        </div>
        <p className="rounded-control bg-tone-warning-bg p-3 text-sm text-tone-warning-fg">
          Este cargo no tiene un precio vigente en el período elegido. Cargá el precio para poder simularlo.
        </p>
      </Card>
    );
  }
  return (
    <Card className="flex flex-col gap-4 p-4 md:p-5">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div className="flex min-w-0 flex-col gap-0.5">
          <h3 className="font-heading text-size-15 font-semibold text-ink">{feeTypeLabel(charge.feeType)}</h3>
          <span className="text-xs text-ink-faint">{dueDateLabel(charge.dueDate)}</span>
        </div>
        <StatusPill tone={outcome.tone}>{outcome.label}</StatusPill>
      </div>

      <div className="flex flex-col gap-0.5">
        <span className="text-sm text-ink-soft">Importe del cargo</span>
        <span className="font-heading text-size-26 font-bold tabular-nums text-ink">{formatMoney(charge.total)}</span>
      </div>

      <ChargeOutcomeNotice charge={charge} invoicesPath={invoicesPath} />

      <dl className="grid grid-cols-[minmax(0,1fr)_auto] gap-x-4 gap-y-1.5 text-sm tabular-nums">
        <dt className="text-ink-soft">Precio de lista</dt>
        <dd className="text-right text-ink">{formatMoney(charge.listPrice)}</dd>
        <dt className="text-ink-soft">Descuento de marketing</dt>
        <dd className="text-right text-ink">{formatDiscountAmount(charge.marketingDiscount)}</dd>
        <dt className="font-semibold text-ink">Precio con marketing</dt>
        <dd className="text-right font-semibold text-ink">{formatMoney(charge.priceWithMarketing)}</dd>
      </dl>

      {charge.discounts.length === 0 ? (
        <p className="text-sm text-ink-soft">Sin descuentos aplicables para este cargo.</p>
      ) : (
        <FeeDiscountsTable discounts={charge.discounts} total={charge.total} />
      )}
    </Card>
  );
}
