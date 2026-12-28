import { Link } from 'react-router-dom';
import { Clock, RefreshCw, Star } from 'lucide-react';
import { ProgressBar } from '@/components/ProgressBar';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { StatCard } from '@/components/StatCard';
import { creditsPercent } from '@/features/workspace/lib/studentHome';

function StatLabel({ icon: Icon, children }) {
  return (
    <span className="flex items-center gap-1.5">
      <Icon className="h-3.5 w-3.5" aria-hidden="true" />
      {children}
    </span>
  );
}

export function StudentHomeKpis({ activeCount, progress, programName, hasSeveralPrograms, progressFailed, onRetryProgress, isLoading }) {
  if (isLoading) {
    return (
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2" role="status" aria-busy="true">
        <span className="sr-only">Cargando tu avance</span>
        <Skeleton className="h-24" />
        <Skeleton className="h-24" />
      </div>
    );
  }

  const usesCredits = progress?.usesCredits !== false;

  return (
    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
      <StatCard label={<StatLabel icon={Clock}>Materias en curso</StatLabel>}>
        <div className="font-heading text-size-22 font-bold text-ink">{activeCount}</div>
        <Button asChild variant="link" size="inline" className="min-h-11 text-size-12 font-bold">
          <Link to="/alumno/mis-carreras">Ver mis materias</Link>
        </Button>
      </StatCard>
      <StatCard label={<StatLabel icon={Star}>{usesCredits || progressFailed ? 'Créditos' : 'Obligatorias pendientes'}</StatLabel>}>
        {progressFailed ? (
          <div role="alert" className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-size-13 font-semibold text-danger-ink">No pudimos cargar tus créditos</span>
            <Button type="button" variant="outline" className="h-11" onClick={onRetryProgress}>
              <RefreshCw className="h-4 w-4" aria-hidden="true" />
              Reintentar
            </Button>
          </div>
        ) : !usesCredits ? (
          <div className="font-heading text-size-22 font-bold text-ink">{progress.obligatoriasPendientes.length}</div>
        ) : (
          <>
            <div className="font-heading text-size-22 font-bold text-ink">
              {progress?.creditosAcumulados ?? '—'}
              {progress?.creditosRequeridos != null && (
                <span className="text-size-16 font-semibold text-ink-faint"> / {progress.creditosRequeridos}</span>
              )}
            </div>
            <ProgressBar
              value={creditsPercent(progress)}
              label={hasSeveralPrograms && programName ? `Créditos acumulados · ${programName}` : 'Créditos acumulados'}
              showValue={false}
              className="mt-2"
            />
          </>
        )}
      </StatCard>
    </div>
  );
}
