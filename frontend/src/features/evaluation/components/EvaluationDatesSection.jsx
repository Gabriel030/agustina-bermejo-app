import { Check, ClipboardCheck, Clock } from 'lucide-react';
import { Card } from '@/components/Card';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { cn } from '@/lib/utils';
import { useEvaluationDatesOfSubject } from '@/features/evaluation/hooks/useStudentExams';
import { describeEvaluationDates, todayKey } from '@/features/evaluation/lib/evaluationDates';

function DateBlock({ row }) {
  if (row.state === 'TO_CONFIRM') {
    return (
      <span aria-hidden="true" className="grid h-11 w-14 place-items-center rounded-control border border-dashed border-border text-size-16 text-ink-faint">
        ?
      </span>
    );
  }
  return (
    <time dateTime={row.date} className="grid h-11 w-14 place-items-center rounded-control bg-neutral-bg text-center leading-tight">
      <span className="font-heading text-size-16 font-bold tabular-nums text-ink">{row.day}</span>
      <span className="text-size-12 font-bold uppercase text-ink-faint">{row.year ? `${row.month} ${row.year.slice(2)}` : row.month}</span>
    </time>
  );
}

function StatePill({ row }) {
  if (row.state === 'DONE') return <StatusPill tone="success" icon={Check}>Realizada</StatusPill>;
  if (row.state === 'NEXT') return <StatusPill tone="accent" icon={Clock}>{`Próxima · ${row.until}`}</StatusPill>;
  if (row.state === 'TO_CONFIRM') return <StatusPill tone="neutral" icon={null}>Fecha a confirmar</StatusPill>;
  return <StatusPill tone="neutral" icon={null}>Pendiente</StatusPill>;
}

function EvaluationRow({ row }) {
  const subtitle = row.weekday ? `${row.weekday} · ${row.kindLabel}` : row.kindLabel;
  return (
    <li
      className={cn(
        'grid grid-cols-[3.5rem_minmax(0,1fr)] items-center gap-x-3 gap-y-1 rounded-control px-2 py-2 min-[521px]:grid-cols-[3.5rem_minmax(0,1fr)_auto]',
        row.state === 'NEXT' && 'bg-accent-soft',
      )}
    >
      <DateBlock row={row} />
      <span className="min-w-0">
        <span className={cn('block truncate text-size-14 font-semibold', row.state === 'DONE' ? 'text-ink-soft' : 'text-ink')}>{row.label}</span>
        <span className="block truncate text-size-12 text-ink-faint">{subtitle}</span>
      </span>
      <span className="col-start-2 min-[521px]:col-start-3">
        <StatePill row={row} />
      </span>
    </li>
  );
}

export function EvaluationDatesSection({ sectionEnrollmentId }) {
  const { data, isLoading, isError, refetch } = useEvaluationDatesOfSubject(sectionEnrollmentId);
  const rows = data?.published ? describeEvaluationDates(data.dates, todayKey()) : [];
  const hasFinal = rows.some((row) => row.kind === 'FINAL');

  return (
    <Card className="flex flex-col gap-4 p-5" aria-label="Fechas de evaluación" role="region">
      <h2 className="flex items-center gap-2 font-heading text-size-15 font-semibold text-ink">
        <ClipboardCheck className="h-4 w-4 text-primary" aria-hidden="true" />
        Fechas de evaluación
      </h2>
      {isLoading ? (
        <div role="status" aria-busy="true" className="flex flex-col gap-2">
          <span className="sr-only">Cargando fechas de evaluación</span>
          <Skeleton className="h-14" />
          <Skeleton className="h-14" />
        </div>
      ) : isError ? (
        <LoadErrorState onRetry={refetch} resource="las fechas de evaluación" bare />
      ) : !data.published || rows.length === 0 ? (
        <p className="text-size-14 font-semibold text-ink-soft">Las fechas todavía no están publicadas.</p>
      ) : (
        <>
          <ul className="flex flex-col">
            {rows.map((row) => (
              <EvaluationRow key={`${row.kind}-${row.sequence}`} row={row} />
            ))}
          </ul>
          {hasFinal && <p className="text-size-12 text-ink-faint">Los finales se confirman en la mesa de examen, donde te inscribís.</p>}
        </>
      )}
    </Card>
  );
}
