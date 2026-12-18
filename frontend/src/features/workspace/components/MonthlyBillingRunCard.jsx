import { Link } from 'react-router-dom';
import { ChevronRight, TriangleAlert } from 'lucide-react';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { InfoTip } from '@/components/charts/InfoTip';
import { Button } from '@/components/ui/button';
import { CardFrame } from '@/features/workspace/components/HomeTaskCard';
import { countProblemItems, currentPeriod, findRealRun, formatPeriod, RUN_STATUS_LABELS, RUN_STATUS_TONES, useMonthlyRuns } from '@/features/billing';

const CARD = { id: 'monthlyBilling', title: 'Facturación del mes', icon: 'receipt' };
const CARD_TIP = 'Corrida que emite las cuotas del mes en curso.';
const RUNS_PATH = '/administrativo/corridas-de-facturacion';

function MonthlyRunSummary({ run }) {
  const problems = countProblemItems(run);
  return (
    <div className="flex flex-col gap-2">
      <StatusPill tone={RUN_STATUS_TONES[run.status] ?? 'neutral'}>{RUN_STATUS_LABELS[run.status] ?? run.status}</StatusPill>
      <p className="text-size-14 text-ink-soft tabular-nums">
        {run.counters.issued} emitidas
        {problems > 0 && ` · ${problems} con fallas`}
      </p>
    </div>
  );
}

function MonthlyRunBody({ runs, period }) {
  if (runs.isPending) {
    return (
      <div className="flex flex-col gap-2" aria-busy="true">
        <Skeleton className="h-6 w-28" />
        <Skeleton className="h-4 w-3/5" />
      </div>
    );
  }
  if (runs.isError) {
    return (
      <p role="alert" className="flex items-center gap-2 text-size-14 font-semibold text-danger-ink">
        <TriangleAlert className="size-[18px]" aria-hidden="true" />
        No pudimos cargar la facturación de {formatPeriod(period)}
      </p>
    );
  }
  const run = findRealRun(runs.data?.items);
  if (!run) {
    return (
      <div className="flex flex-col gap-2">
        <StatusPill tone="neutral">Sin corrida</StatusPill>
        <p className="text-size-14 text-ink-soft">Todavía no corrió.</p>
      </div>
    );
  }
  return <MonthlyRunSummary run={run} />;
}

export function MonthlyBillingRunCard() {
  const period = currentPeriod();
  const runs = useMonthlyRuns({ period });
  return (
    <CardFrame card={CARD} tone="neutral">
      <div className="col-span-2 flex min-w-0 flex-col gap-3">
        <div className="flex min-w-0 items-center gap-1">
          <h3 className="font-heading text-size-16 font-semibold leading-tight text-ink">{CARD.title}</h3>
          <InfoTip label={`Qué significa ${CARD.title}`}>{CARD_TIP}</InfoTip>
        </div>
        <p className="text-size-13 text-ink-faint">{formatPeriod(period)}</p>
        <MonthlyRunBody runs={runs} period={period} />
        <div>
          <Button asChild variant="text" size="inline" className="gap-1 text-size-13 font-semibold">
            <Link to={RUNS_PATH}>
              Ver corridas
              <ChevronRight className="h-4 w-4" aria-hidden="true" />
            </Link>
          </Button>
        </div>
      </div>
    </CardFrame>
  );
}
