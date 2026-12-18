import { Link, useParams } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { useNightlyRuns } from '@/features/billing/hooks/useNightlyRuns';
import { BillingRunStepsTable } from './BillingRunStepsTable';
import { RUN_STATUS_LABELS, RUN_STATUS_TONES, TRIGGER_LABELS, formatRunDuration, formatRunStart } from './nightlyRunLabels';
import { findRunById } from './runFilters';

function RunFact({ label, children }) {
  return (
    <div className="flex flex-col gap-1">
      <span className="text-xs font-semibold uppercase tracking-wide text-ink-faint">{label}</span>
      <div className="text-sm text-ink">{children}</div>
    </div>
  );
}

export function BillingRunDetailPage() {
  const { nightlyRunId } = useParams();
  const runs = useNightlyRuns();

  if (runs.isLoading) {
    return (
      <PageContainer title="Corrida de facturación">
        <div className="flex flex-col gap-4" aria-busy="true">
          <Skeleton className="h-24 w-full" />
          <Skeleton className="h-64 w-full" />
        </div>
      </PageContainer>
    );
  }

  if (runs.isError) {
    return (
      <PageContainer title="Corrida de facturación">
        <LoadErrorState error={runs.error} resource="la corrida" onRetry={runs.refetch} />
      </PageContainer>
    );
  }

  const run = findRunById(runs.data ?? [], nightlyRunId);

  if (!run) {
    return (
      <PageContainer title="Corrida de facturación">
        <Card>
          <EmptyState
            title="No encontramos esa corrida"
            description="Puede que ya no esté disponible."
            action={
              <Button variant="outline" asChild>
                <Link to="..">Volver a las corridas</Link>
              </Button>
            }
          />
        </Card>
      </PageContainer>
    );
  }

  return (
    <PageContainer title={`Corrida n.° ${run.id}`}>
      <Card className="grid grid-cols-2 gap-4 p-4 sm:grid-cols-4">
        <RunFact label="Fecha">
          <span className="tabular-nums">{formatRunStart(run)}</span>
        </RunFact>
        <RunFact label="Tipo">{TRIGGER_LABELS[run.trigger] ?? run.trigger}</RunFact>
        <RunFact label="Duración">
          <span className="tabular-nums">{formatRunDuration(run.durationSeconds)}</span>
        </RunFact>
        <RunFact label="Estado">
          <StatusPill tone={RUN_STATUS_TONES[run.status] ?? 'neutral'}>{RUN_STATUS_LABELS[run.status] ?? run.status}</StatusPill>
        </RunFact>
      </Card>
      <Card className="p-0">
        <BillingRunStepsTable run={run} />
      </Card>
    </PageContainer>
  );
}
