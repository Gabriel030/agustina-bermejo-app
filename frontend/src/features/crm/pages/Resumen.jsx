import { useMemo } from 'react';
import { Link } from 'react-router-dom';
import { CalendarCheck, Clock, TriangleAlert, UserCheck, UserRoundX, Users, UsersRound } from 'lucide-react';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { StatCard } from '@/components/StatCard';
import { ChartFrame, TrendBarChart } from '@/components/charts';
import { CrmNoAccess } from '@/features/crm/components/CrmNoAccess';
import { BAR_ROW_HEIGHT, BarList } from '@/features/crm/components/BarList';
import { useCrmSummary, useMyProspectTaskFacets } from '@/features/crm/hooks/useProspectCrm';
import { LOSS_REASON_LABEL, SOURCE_LABEL, STAGE_LABEL } from '@/features/crm/lib/prospectCrm';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';

const FUNNEL_STAGES = ['NEW', 'CONTACTED', 'MEETING', 'DOCUMENTATION', 'APPLICATION_SUBMITTED', 'ENROLLED'];
const ACTIVE_STAGES = ['NEW', 'CONTACTED', 'MEETING', 'DOCUMENTATION', 'APPLICATION_SUBMITTED'];
const NOT_CONTACTED = ['NEVER', 'BETWEEN_3_AND_7_DAYS', 'OVER_7_DAYS'];
const HOURS_PER_DAY = 24;

function countOf(list, key, value) {
  return list?.find((entry) => entry[key] === value)?.total ?? 0;
}

const MONTH_LABELS = ['Ene', 'Feb', 'Mar', 'Abr', 'May', 'Jun', 'Jul', 'Ago', 'Sep', 'Oct', 'Nov', 'Dic'];

function monthLabel(month) {
  return MONTH_LABELS[Number(month.slice(5, 7)) - 1];
}

function formatDays(hours) {
  return (hours / HOURS_PER_DAY).toLocaleString('es-AR', { maximumFractionDigits: 1, minimumFractionDigits: 1 });
}

function KpiLink({ to, label, icon, value, caption, tone, alert = false }) {
  return (
    <Link to={to} className="block rounded-card focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)">
      <StatCard label={label} icon={icon} className="h-full hover:border-primary">
        <div className="flex items-center gap-2">
          <span className={`font-heading text-size-30 font-bold leading-tight ${tone ?? 'text-ink'}`}>{value}</span>
          {alert && value > 0 && (
            <>
              <TriangleAlert className={`size-5 ${tone ?? 'text-warning-ink'}`} aria-hidden="true" />
              <span className="sr-only">Requiere atención</span>
            </>
          )}
        </div>
        <div className="text-size-12 text-ink-soft">{caption}</div>
      </StatCard>
    </Link>
  );
}

function BarChartCard({ title, subtitle, info, rows, categoryLabel, valueLabel, tone, emptyTitle }) {
  const hasValues = rows.some((row) => row.value > 0);
  return (
    <ChartFrame
      title={title}
      subtitle={subtitle}
      info={info}
      ariaLabel={`${title}: ${rows.map((row) => `${row.label} ${row.value}`).join(', ')}`}
      data={hasValues ? rows.map((row) => ({ label: row.label, total: row.value })) : []}
      toggleWhenEmpty
      series={[{ key: 'total', label: valueLabel }]}
      categoryLabel={categoryLabel}
      height={Math.max(1, rows.length) * BAR_ROW_HEIGHT}
      emptyTitle={emptyTitle}
    >
      <BarList items={rows} tone={tone} />
    </ChartFrame>
  );
}

function SummaryBody({ summary, taskFacets, basePath }) {
  const crm = `${basePath}/crm`;
  const stageRows = FUNNEL_STAGES.map((stage) => ({
    key: stage,
    label: STAGE_LABEL[stage],
    value: countOf(summary.byStage, 'stage', stage),
    to: `${crm}/interesados?f_stage=${stage}`,
  }));
  const active = ACTIVE_STAGES.reduce((sum, stage) => sum + countOf(summary.byStage, 'stage', stage), 0);
  const assigneeRows = [
    ...summary.byAssignee.map((entry) => ({
      key: String(entry.personId),
      label: entry.personName ?? `Persona ${entry.personId}`,
      value: entry.total,
      to: `${crm}/interesados?f_assignee=${entry.personId}`,
    })),
    ...(summary.unassigned > 0
      ? [{ key: 'none', label: 'Sin asignar', value: summary.unassigned, to: `${crm}/interesados?f_assignee=none` }]
      : []),
  ];
  const sourceRows = summary.bySource.map((entry) => ({
    key: entry.source ?? 'none',
    label: entry.source ? (SOURCE_LABEL[entry.source] ?? entry.source) : 'Sin origen',
    value: entry.total,
    to: `${crm}/interesados?f_source=${entry.source ?? 'none'}`,
  }));
  const lossRows = summary.lossReasons.map((entry) => ({
    key: entry.reason,
    label: LOSS_REASON_LABEL[entry.reason] ?? entry.reason,
    value: entry.total,
  }));
  const monthRows = summary.registeredByMonth.map((entry) => ({ label: monthLabel(entry.month), total: entry.total }));
  const today = taskFacets?.due.find((entry) => entry.value === 'TODAY')?.count ?? 0;
  const overdue = taskFacets?.due.find((entry) => entry.value === 'OVERDUE')?.count ?? 0;

  return (
    <div className="flex flex-col gap-4">
      <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-5">
        <KpiLink
          to={`${crm}/interesados?f_stage=${ACTIVE_STAGES.join(',')}`}
          label="Interesados activos"
          icon={Users}
          value={active}
          caption="Sin inscriptos ni perdidos"
        />
        <KpiLink
          to={`${crm}/interesados?f_lastContactAt=${NOT_CONTACTED.join(',')}`}
          label="Sin contactar"
          icon={UserRoundX}
          value={summary.notContactedOverThreeDays}
          caption="Nuevos con más de 3 días sin contacto"
          tone="text-warning-ink"
          alert
        />
        <KpiLink
          to={`${crm}/interesados?f_assignee=none`}
          label="Sin asignar"
          icon={UsersRound}
          value={summary.unassigned}
          caption="Nadie los atiende todavía"
          tone="text-warning-ink"
          alert
        />
        <KpiLink to={`${crm}/mis-tareas?f_dueDate=TODAY`} label="Mis tareas hoy" icon={CalendarCheck} value={today} caption="Para hacer hoy" />
        <KpiLink to={`${crm}/mis-tareas?f_dueDate=OVERDUE`} label="Vencidas" icon={Clock} value={overdue} caption="Mías, ordenadas por antigüedad" tone="text-danger" alert />
      </div>
      <div className="grid items-start gap-4 lg:grid-cols-2">
        <BarChartCard
          title="Embudo"
          subtitle="Interesados en cada etapa"
          info="Cuántos interesados hay hoy en cada etapa. Inscripto se completa solo cuando se aprueba la solicitud de ingreso."
          rows={stageRows}
          categoryLabel="Etapa"
          valueLabel="Interesados"
          emptyTitle="Todavía no hay interesados"
        />
        <BarChartCard
          title="Por responsable"
          subtitle="Interesados asignados a cada persona"
          rows={assigneeRows}
          categoryLabel="Responsable"
          valueLabel="Interesados"
          emptyTitle="Todavía no hay interesados asignados"
        />
        <BarChartCard
          title="Por origen"
          subtitle="De dónde llegan los interesados"
          rows={sourceRows}
          categoryLabel="Origen"
          valueLabel="Interesados"
          emptyTitle="Todavía no hay interesados"
        />
        <TrendBarChart
          title="Nuevos por mes"
          subtitle="Interesados registrados, últimos meses"
          ariaLabel="Interesados registrados por mes"
          data={monthRows}
          series={[{ key: 'total', label: 'Interesados nuevos' }]}
          categoryLabel="Mes"
          valueLabels
          toggleWhenEmpty
          height={240}
          emptyTitle="Todavía no hay registros"
        />
        <BarChartCard
          title="Motivos de pérdida"
          subtitle="Interesados perdidos por motivo"
          rows={lossRows}
          categoryLabel="Motivo"
          valueLabel="Interesados"
          tone="danger"
          emptyTitle="Todavía no hay interesados perdidos"
        />
        <Card className="flex min-w-0 flex-col gap-3 p-5">
          <div>
            <h3 className="font-heading text-size-15 font-semibold text-ink">Primer contacto</h3>
            <p className="text-size-12 text-ink-soft">Tiempo desde que entra el interesado hasta el primer registro</p>
          </div>
          {summary.averageHoursToFirstContact == null ? (
            <EmptyState icon={UserCheck} title="Todavía no hay contactos registrados" />
          ) : (
            <div className="flex flex-col gap-1">
              <p className="flex items-baseline gap-2">
                <span className="font-heading text-size-30 font-bold tabular-nums text-ink">{formatDays(summary.averageHoursToFirstContact)}</span>
                <span className="text-size-14 font-semibold text-ink">días</span>
              </p>
              <p className="text-size-13 text-ink-soft">Promedio de días hasta el primer contacto registrado</p>
            </div>
          )}
        </Card>
      </div>
    </div>
  );
}

export function Resumen() {
  const basePath = useReviewBasePath();
  const summary = useCrmSummary();
  const taskFacets = useMyProspectTaskFacets({});
  const forbidden = summary.isError && summary.error?.status === 403;
  const body = useMemo(() => {
    if (summary.isLoading) {
      return (
        <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-5" aria-busy="true" aria-label="Cargando">
          {Array.from({ length: 4 }, (_, index) => (
            <Skeleton key={index} className="h-28 w-full rounded-card" />
          ))}
        </div>
      );
    }
    if (forbidden) return <CrmNoAccess />;
    if (summary.isError) return <LoadErrorState error={summary.error} onRetry={summary.refetch} resource="el resumen" />;
    return <SummaryBody summary={summary.data} taskFacets={taskFacets.data} basePath={basePath} />;
  }, [summary.isLoading, summary.isError, summary.error, summary.data, summary.refetch, forbidden, taskFacets.data, basePath]);

  return (
    <PageContainer title="Resumen" description="Cómo viene el embudo de admisiones.">
      {body}
    </PageContainer>
  );
}
