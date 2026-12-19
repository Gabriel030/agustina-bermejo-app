import { Link } from 'react-router-dom';
import { Card } from '@/components/Card';
import { ChevronRight, Lock, RefreshCw, ShieldCheck, TriangleAlert } from 'lucide-react';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { InfoTip } from '@/components/charts/InfoTip';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';

const TITLE = 'Estado del instituto';
const TIP = 'Un vistazo a lo que mantiene el instituto funcionando: backups, avisos por WhatsApp, bloqueo por deuda y emisión mensual.';
const ROW_CLASS = 'grid min-h-14 grid-cols-[minmax(0,1fr)_auto_auto] items-center gap-3 rounded-control border border-border bg-surface p-3';

function RowText({ row }) {
  return (
    <span className="min-w-0">
      <span className="block text-size-14 font-semibold text-ink">{row.label}</span>
      {row.detail && <span className="block text-size-12 text-ink-faint">{row.detail}</span>}
    </span>
  );
}

function ReadyRow({ row }) {
  return (
    <Link to={row.to} className={cn(ROW_CLASS, 'transition-colors hover:bg-neutral-bg/60 focus-visible:outline-2 focus-visible:outline-(--focus-ring)')}>
      <RowText row={row} />
      <StatusPill tone={row.tone}>{row.status}</StatusPill>
      <ChevronRight className="size-4 text-ink-faint" aria-hidden="true" />
    </Link>
  );
}

function LoadingRow({ row }) {
  return (
    <div className={ROW_CLASS} aria-busy="true">
      <span className="text-size-14 font-semibold text-ink">{row.label}</span>
      <Skeleton className="h-6 w-24 rounded-full" />
      <span className="w-4" aria-hidden="true" />
    </div>
  );
}

function ForbiddenRow({ row }) {
  return (
    <div className={ROW_CLASS}>
      <span className="text-size-14 font-semibold text-ink">{row.label}</span>
      <span className="flex items-center gap-1.5 text-size-13 font-semibold text-ink-faint">
        <Lock className="size-4" aria-hidden="true" />
        No tenés acceso a esto
      </span>
      <span className="w-4" aria-hidden="true" />
    </div>
  );
}

function ErrorRow({ row }) {
  return (
    <div className={ROW_CLASS}>
      <span className="text-size-14 font-semibold text-ink">{row.label}</span>
      <span role="alert" className="flex items-center gap-1.5 text-size-13 font-semibold text-danger-ink">
        <TriangleAlert className="size-4" aria-hidden="true" />
        No pudimos cargarlo
      </span>
      <Button type="button" variant="text" size="inline" onClick={row.retry}>
        <RefreshCw className="size-4" aria-hidden="true" />
        Reintentar
      </Button>
    </div>
  );
}

const ROW_BY_STATE = { loading: LoadingRow, forbidden: ForbiddenRow, error: ErrorRow, ready: ReadyRow };

export function InstituteStatusCard({ rows }) {
  return (
    <Card as="section" aria-label={TITLE} className="flex min-w-0 flex-col gap-3 p-4">
      <div className="flex min-h-9 items-center gap-3">
        <span
          className={cn(
            'grid size-9 shrink-0 place-items-center rounded-control',
            'bg-neutral-bg text-neutral-ink',
          )}
        >
          <ShieldCheck className="size-[18px]" aria-hidden="true" />
        </span>
        <h3 className="font-heading text-size-16 font-semibold leading-tight text-ink">{TITLE}</h3>
        <InfoTip label={`Qué significa ${TITLE}`}>{TIP}</InfoTip>
      </div>
      <ul className="flex flex-col gap-2">
        {rows.map((row) => {
          const Row = ROW_BY_STATE[row.state];
          return (
            <li key={row.id}>
              <Row row={row} />
            </li>
          );
        })}
      </ul>
    </Card>
  );
}
