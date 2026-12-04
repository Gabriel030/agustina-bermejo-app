import { CircleCheck, Clock } from 'lucide-react';
import { Skeleton } from '@/components/Skeleton';

function pendingLabel(total) {
  return total === 1 ? 'pendiente' : 'pendientes';
}

function unsettledLabel(count) {
  return count === 1 ? '1 tarjeta sin cargar' : `${count} tarjetas sin cargar`;
}

function ageLabel(days) {
  if (days === 0) return 'lo más antiguo es de hoy';
  return `lo más antiguo espera hace ${days} ${days === 1 ? 'día' : 'días'}`;
}

function SummaryBody({ summary }) {
  const { total, oldestAgeDays, unsettledCount, allClear } = summary;
  if (allClear || (total === 0 && unsettledCount === 0)) {
    return (
      <span className="inline-flex items-center gap-2 font-bold text-success-ink">
        <CircleCheck className="size-4" aria-hidden="true" />
        Sin pendientes
      </span>
    );
  }
  if (unsettledCount > 0) {
    return (
      <>
        {total > 0 && (
          <span className="inline-flex items-center gap-2">
            <Clock className="size-4 text-ink-faint" aria-hidden="true" />
            <span>
              Al menos <b className="font-bold text-ink">{total} {pendingLabel(total)}</b>
            </span>
          </span>
        )}
        {total > 0 && <span className="text-ink-faint max-sm:hidden" aria-hidden="true">·</span>}
        <span>{unsettledLabel(unsettledCount)}</span>
      </>
    );
  }
  return (
    <>
      <span className="inline-flex items-center gap-2">
        <Clock className="size-4 text-ink-faint" aria-hidden="true" />
        <b className="font-bold text-ink">{total} {pendingLabel(total)}</b>
      </span>
      {oldestAgeDays !== null && (
        <>
          <span className="text-ink-faint max-sm:hidden" aria-hidden="true">·</span>
          <span>{ageLabel(oldestAgeDays)}</span>
        </>
      )}
    </>
  );
}

export function HomeSummary({ summary }) {
  return (
    <div role="status" className="flex flex-wrap items-center gap-x-2 gap-y-1 text-size-14 text-ink-soft sm:text-size-16 max-sm:flex-col max-sm:items-start max-sm:gap-y-0.5">
      {summary.loading ? <Skeleton className="h-5 w-72 max-w-full" /> : <SummaryBody summary={summary} />}
    </div>
  );
}
