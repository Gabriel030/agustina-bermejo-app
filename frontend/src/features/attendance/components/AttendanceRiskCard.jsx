import { Link } from 'react-router-dom';
import { Check, ChevronRight, CircleAlert, Lock, RefreshCw, TriangleAlert } from 'lucide-react';
import { GlassCard } from '@/components/GlassCard';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { InfoTip } from '@/components/charts/InfoTip';
import { Button } from '@/components/ui/button';
import { useAttendanceRiskCount } from '@/features/attendance/hooks/useAttendanceRisk';
import { exceededMaximumCount } from '@/features/attendance/lib/attendanceRiskList';

const CARD_TITLE = 'Alumnos en riesgo';
const CARD_TIP = 'Alumnos con inasistencias por encima del 80 % del máximo permitido en su materia. Se calcula al consultar, no se guarda.';
const CHIP_FOCUS = 'rounded-full focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)';

function CardHeader() {
  return (
    <div className="flex items-center gap-3">
      <span className="grid size-9 shrink-0 place-items-center rounded-full bg-warning-bg text-warning-ink">
        <TriangleAlert className="size-[18px]" aria-hidden="true" />
      </span>
      <h3 className="min-w-0 flex-1 font-heading text-size-16 font-semibold leading-tight text-ink">{CARD_TITLE}</h3>
      <InfoTip label={`Qué significa ${CARD_TITLE}`} className="z-10">
        {CARD_TIP}
      </InfoTip>
    </div>
  );
}

function CardLoading() {
  return (
    <div className="flex flex-col gap-2" aria-busy="true">
      <Skeleton className="h-8 w-2/5" />
      <Skeleton className="h-6 w-3/5" />
    </div>
  );
}

function CardForbidden() {
  return (
    <p className="flex items-center gap-2 text-size-14 font-semibold text-ink-faint">
      <Lock className="size-[18px]" aria-hidden="true" />
      No tenés acceso a esto
    </p>
  );
}

function CardError({ onRetry }) {
  return (
    <div role="alert" className="flex flex-col items-start gap-2">
      <p className="flex items-center gap-2 text-size-14 font-semibold text-danger-ink">
        <CircleAlert className="size-[18px]" aria-hidden="true" />
        No pudimos cargar esta tarjeta
      </p>
      <Button type="button" variant="outline" size="sm" onClick={onRetry}>
        <RefreshCw className="size-4" aria-hidden="true" />
        Reintentar
      </Button>
    </div>
  );
}

function CardNoRisk() {
  return (
    <div className="flex flex-col gap-1">
      <span className="font-heading text-size-greeting font-semibold leading-none tabular-nums text-ink">0</span>
      <p className="flex items-center gap-2 text-size-14 font-semibold text-success-ink">
        <Check className="size-[18px]" aria-hidden="true" />
        Sin alumnos en riesgo
      </p>
    </div>
  );
}

function CardCounts({ listPath, counts }) {
  return (
    <div className="flex flex-col gap-2">
      <span className="font-heading text-size-greeting font-semibold leading-none tabular-nums text-ink">{counts.total}</span>
      <div className="flex flex-wrap gap-2">
        <Link to={`${listPath}?status=FREE`} className={CHIP_FOCUS}>
          <StatusPill tone="danger">{exceededMaximumCount(counts.free)}</StatusPill>
        </Link>
        <Link to={`${listPath}?status=NEAR_LIMIT`} className={CHIP_FOCUS}>
          <StatusPill tone="warning">{counts.nearLimit} cerca del límite</StatusPill>
        </Link>
      </div>
    </div>
  );
}

function CardBody({ listPath, query }) {
  if (query.isPending) return <CardLoading />;
  if (query.isError && query.error?.status === 403) return <CardForbidden />;
  if (query.isError) return <CardError onRetry={query.refetch} />;
  if (query.data.total === 0) return <CardNoRisk />;
  return <CardCounts listPath={listPath} counts={query.data} />;
}

export function AttendanceRiskCard({ role }) {
  const listPath = `/${role}/asistencia/en-riesgo`;
  const query = useAttendanceRiskCount();
  const showsListLink = !query.isPending && !query.isError;
  return (
    <GlassCard role="region" aria-label={CARD_TITLE} className="flex flex-col gap-4 p-4">
      <CardHeader />
      <CardBody listPath={listPath} query={query} />
      {showsListLink && (
        <div className="mt-auto flex justify-end">
          <Button asChild variant="text" size="sm">
            <Link to={listPath}>
              Ver listado
              <ChevronRight className="size-4" aria-hidden="true" />
            </Link>
          </Button>
        </div>
      )}
    </GlassCard>
  );
}
