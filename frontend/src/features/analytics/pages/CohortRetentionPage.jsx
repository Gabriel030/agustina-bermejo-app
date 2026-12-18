import { useSearchParams } from 'react-router-dom';
import { GraduationCap, Lock, TriangleAlert, UserMinus, UsersRound } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { StatCard } from '@/components/StatCard';
import { Skeleton } from '@/components/Skeleton';
import { InfoTip } from '@/components/charts/InfoTip';
import { StackedBarChart, TrendBarChart } from '@/components/charts';
import { Button } from '@/components/ui/button';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { usePrograms } from '@/features/academic-structure';
import { useCohortRetention } from '@/features/analytics/hooks/useCohortRetention';
import {
  COHORT_RETENTION_OUTCOMES,
  cohortOutcomeRows,
  cohortRetentionRows,
  cohortRetentionTotals,
  formatRetention,
} from '@/features/analytics/lib/cohortRetention';
import { formatDecimal } from '@/lib/formatNumber';

const PAGE_TITLE = 'Retención por cohorte';
const PAGE_DESCRIPTION = 'Cuántos alumnos de cada cohorte siguen en la carrera.';
const ALL_PROGRAMS = 'all';

const PAGE_HELP = (
  <InfoTip label="Qué es esta pantalla">
    Un alumno cuenta como deserción si se dio de baja con motivo abandono, o si no cursó en los dos últimos períodos cerrados ni cursa en uno vigente. La retención es la parte de la cohorte que no desertó. Se calcula al consultar, no se guarda.
  </InfoTip>
);

const OUTCOME_SERIES = COHORT_RETENTION_OUTCOMES.map((outcome) => ({
  ...outcome,
  stack: 'outcome',
  color: { graduated: 'var(--success)', active: 'var(--accent)', otherWithdrawn: 'var(--warning)', droppedOut: 'var(--danger)' }[outcome.key],
}));

function Forbidden() {
  return (
    <Card className="flex flex-1 flex-col p-12" role="alert">
      <EmptyState icon={<Lock className="size-8 text-ink-faint" aria-hidden="true" />} title="No tenés permiso para ver esta pantalla" />
    </Card>
  );
}

function LoadError({ onRetry }) {
  return (
    <Card className="flex flex-1 flex-col p-12" role="alert">
      <EmptyState
        icon={<TriangleAlert className="size-8 text-danger-ink" aria-hidden="true" />}
        title="No pudimos cargar la retención"
        description="Revisá tu conexión y volvé a intentarlo."
        action={
          <Button variant="outline" onClick={onRetry}>
            Reintentar
          </Button>
        }
      />
    </Card>
  );
}

function ProgramFilter({ value, onChange }) {
  const programs = usePrograms();
  const options = programs.data ?? [];
  return (
    <Select value={value} onValueChange={onChange} disabled={programs.isLoading || programs.isError}>
      <SelectTrigger className="w-full sm:w-72" aria-label="Filtrar por carrera">
        <SelectValue placeholder="Todas las carreras" />
      </SelectTrigger>
      <SelectContent>
        <SelectItem value={ALL_PROGRAMS}>Todas las carreras</SelectItem>
        {options.map((program) => (
          <SelectItem key={program.id} value={String(program.id)}>
            {program.name}
          </SelectItem>
        ))}
      </SelectContent>
    </Select>
  );
}

function Totals({ cohorts, loading }) {
  const totals = cohortRetentionTotals(cohorts);
  const value = (content) => (loading ? <Skeleton className="h-8 w-20" /> : <span className="font-heading text-size-30 font-bold text-ink">{content}</span>);
  return (
    <div className="grid gap-4 sm:grid-cols-3">
      <StatCard label="Retención" icon={UsersRound} hint="De todas las cohortes">
        {value(formatRetention(totals.retention))}
      </StatCard>
      <StatCard label="Desertaron" icon={UserMinus} hint="Baja por abandono o sin cursar">
        {value(formatDecimal(totals.droppedOut))}
      </StatCard>
      <StatCard label="Egresaron" icon={GraduationCap} hint="Inscripción completada">
        {value(formatDecimal(totals.graduated))}
      </StatCard>
    </div>
  );
}

export function CohortRetentionPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const programId = searchParams.get('programId');
  const retention = useCohortRetention({ programId });
  const cohorts = retention.data?.cohorts ?? [];

  const setProgram = (value) => setSearchParams(value === ALL_PROGRAMS ? new URLSearchParams() : new URLSearchParams({ programId: value }), { replace: true });

  if (retention.isError && !retention.data) {
    return (
      <PageContainer title={PAGE_TITLE} description={PAGE_DESCRIPTION} titleHelp={PAGE_HELP}>
        {retention.error?.status === 403 ? <Forbidden /> : <LoadError onRetry={retention.refetch} />}
      </PageContainer>
    );
  }

  return (
    <PageContainer title={PAGE_TITLE} description={PAGE_DESCRIPTION} titleHelp={PAGE_HELP}>
      <ProgramFilter value={programId ?? ALL_PROGRAMS} onChange={setProgram} />
      <Totals cohorts={cohorts} loading={retention.isLoading} />
      <h2 className="sr-only">Gráficos por cohorte</h2>
      <div className="grid items-start gap-4 lg:grid-cols-2">
        <TrendBarChart
          title="Retención"
          subtitle="Parte de cada cohorte que no desertó"
          info="Alumnos de la cohorte menos los que desertaron, sobre el total de la cohorte."
          ariaLabel="Retención por cohorte"
          data={cohortRetentionRows(cohorts)}
          series={[{ key: 'retention', label: 'Retención' }]}
          unit="percent"
          categoryLabel="Cohorte"
          valueLabels
          loading={retention.isLoading}
          emptyTitle="Todavía no hay cohortes con alumnos"
          height={260}
        />
        <StackedBarChart
          title="Qué pasó con cada cohorte"
          subtitle="Alumnos por situación"
          info="Cada alumno cuenta en una sola situación: egresó, sigue cursando, tuvo otra baja o desertó."
          ariaLabel="Situación de los alumnos por cohorte"
          data={cohortOutcomeRows(cohorts)}
          series={OUTCOME_SERIES}
          unit="count"
          categoryLabel="Cohorte"
          loading={retention.isLoading}
          emptyTitle="Todavía no hay cohortes con alumnos"
          height={260}
        />
      </div>
    </PageContainer>
  );
}
