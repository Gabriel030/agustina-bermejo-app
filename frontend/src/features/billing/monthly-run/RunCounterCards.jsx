import { AlertTriangle, Banknote, CheckCircle2 } from 'lucide-react';
import { StatCard } from '@/components/StatCard';
import { formatMoneyTrimmed } from '@/lib/utils';

export function RunCounterCards({ counters, issuedTotal }) {
  return (
    <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
      <StatCard label="Emitidas" hint={`Ya emitidas antes: ${counters?.alreadyIssued ?? 0}`}>
        <div className="flex items-center gap-2">
          <CheckCircle2 className="size-5 shrink-0 text-success" aria-hidden="true" />
          <span className="font-heading text-3xl font-bold text-ink" data-testid="counter-issued">
            {counters?.issued ?? 0}
          </span>
        </div>
      </StatCard>
      <StatCard label="Con error" hint={`Reintentos agotados: ${counters?.retriesExhausted ?? 0}`}>
        <div className="flex items-center gap-2">
          <AlertTriangle className="size-5 shrink-0 text-danger" aria-hidden="true" />
          <span className="font-heading text-3xl font-bold text-ink" data-testid="counter-failed">
            {(counters?.failed ?? 0) + (counters?.retriesExhausted ?? 0)}
          </span>
        </div>
      </StatCard>
      <StatCard label="Importe emitido" hint={issuedTotal ? 'Total de los comprobantes emitidos' : 'Sin comprobantes emitidos'} className="max-sm:col-span-2">
        <div className="flex items-center gap-2">
          <Banknote className="size-5 shrink-0 text-ink-faint" aria-hidden="true" />
          <span className="font-heading text-3xl font-bold text-ink" data-testid="counter-issued-total">
            {issuedTotal ? formatMoneyTrimmed(issuedTotal) : '—'}
          </span>
        </div>
      </StatCard>
    </div>
  );
}
