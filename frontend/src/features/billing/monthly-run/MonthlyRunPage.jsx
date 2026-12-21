import { useState } from 'react';
import { FlaskConical, CalendarDays, Send } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { EmptyState } from '@/components/EmptyState';
import { Card } from '@/components/Card';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { TabCount } from '@/components/TabCount';
import { Button } from '@/components/ui/button';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { useAuth } from '@/context/AuthContext';
import { useMonthlyRuns, useSimulateMonthlyRun } from '@/features/billing/hooks/useMonthlyRuns';
import { ManualIssuanceSimulationPanel } from './ManualIssuanceSimulationPanel';
import { MonthlyRunHeader } from './MonthlyRunHeader';
import { MonthlyRunHistoryTable } from './MonthlyRunHistoryTable';
import { MonthlyRunItemsTable } from './MonthlyRunItemsTable';
import { RunCounterCards } from './RunCounterCards';
import { RunProgressCard } from './RunProgressCard';
import { RunReviewBanner } from './RunReviewBanner';
import { RunSupervisionBanner } from './RunSupervisionBanner';
import { countProblemItems, currentPeriod, findRealRun, formatPeriod, nextAutomaticIssuance, periodOf } from './monthlyRunLabels';

export function MonthlyRunPage() {
  const maxPeriod = currentPeriod();
  const [period, setPeriod] = useState(maxPeriod);
  const [simulationOpen, setSimulationOpen] = useState(false);
  const { usuario } = useAuth();
  const isDirector = Boolean(usuario?.roles?.includes('DIRECTOR'));
  const simulation = useSimulateMonthlyRun();
  const periodRuns = useMonthlyRuns({ period });
  const allRuns = useMonthlyRuns();
  const run = findRealRun(periodRuns.data?.items);
  const history = (allRuns.data?.items ?? []).filter((candidate) => candidate.mode === 'REAL' && periodOf(candidate) !== period);
  const isRunning = run?.status === 'RUNNING';

  function runSimulation() {
    setSimulationOpen(true);
    simulation.mutate({ period });
  }

  function closeSimulation() {
    setSimulationOpen(false);
    simulation.reset();
  }

  function changePeriod(nextPeriod) {
    closeSimulation();
    setPeriod(nextPeriod);
  }

  const problemCount = countProblemItems(run);

  return (
    <PageContainer
      title="Emisión mensual"
      description="Estado de la corrida de cada período, reintentos y recuperación manual"
      action={
        <div className="flex flex-wrap items-center gap-2">
          <Button type="button" variant="primary" disabled={isRunning || simulation.isPending} onClick={runSimulation}>
            <FlaskConical aria-hidden="true" />
            Simular emisión
          </Button>
          <Button
            type="button"
            variant="outline"
            disabled={!isDirector || isRunning || simulation.isPending}
            aria-describedby={isDirector ? undefined : 'execute-now-reason'}
            onClick={runSimulation}
          >
            <Send aria-hidden="true" />
            Ejecutar emisión ahora
          </Button>
          {!isDirector && (
            <span id="execute-now-reason" className="text-xs text-ink-soft">
              La emisión la hace dirección.
            </span>
          )}
        </div>
      }
    >
      <MonthlyRunHeader period={period} maxPeriod={maxPeriod} run={run} onPeriodChange={changePeriod} />
      {periodRuns.isLoading && <Skeleton className="h-28 w-full rounded-control" />}
      {periodRuns.isError && (
        <Card>
          <EmptyState
            title="No pudimos cargar la corrida del período."
            action={
              <Button type="button" variant="outline" onClick={() => periodRuns.refetch()}>
                Reintentar
              </Button>
            }
          />
        </Card>
      )}
      {periodRuns.isSuccess && (
        <>
          <Notice tone="accent" role="note">
            Próxima emisión automática: {nextAutomaticIssuance()}.
          </Notice>
          <RunSupervisionBanner period={period} run={run} isCurrentPeriod={period === maxPeriod} />
          <RunReviewBanner period={period} run={run} />
          {simulationOpen && (
            <ManualIssuanceSimulationPanel
              period={period}
              run={run}
              isCurrentPeriod={period === maxPeriod}
              isDirector={isDirector}
              simulation={simulation}
              onRerun={runSimulation}
              onClose={closeSimulation}
              onIssued={closeSimulation}
            />
          )}
          {isRunning && <RunProgressCard counters={run.counters} />}
          {run && !isRunning && <RunCounterCards counters={run.counters} issuedTotal={run.issuedTotal} />}
          <Tabs defaultValue="items" className="gap-4">
            <TabsList variant="line">
              <TabsTrigger value="items">
                Ítems
                <TabCount count={problemCount} />
              </TabsTrigger>
              <TabsTrigger value="history">
                Historial
              </TabsTrigger>
            </TabsList>
            <TabsContent value="items">
              {run ? (
                <MonthlyRunItemsTable key={run.id} monthlyRunId={run.id} counters={run.counters} />
              ) : (
                <Card className="p-0">
                  <EmptyState icon={CalendarDays} title={`No hay corrida de ${formatPeriod(period)}`} description="Cuando corra, vas a ver acá cada alumno y su resultado." />
                </Card>
              )}
            </TabsContent>
            <TabsContent value="history">
              <Card className="p-0">
                <MonthlyRunHistoryTable
                  runs={history}
                  isLoading={allRuns.isLoading}
                  isError={allRuns.isError}
                  onRetry={allRuns.refetch}
                  onSelectRun={(selected) => changePeriod(periodOf(selected))}
                />
              </Card>
            </TabsContent>
          </Tabs>
        </>
      )}
    </PageContainer>
  );
}
