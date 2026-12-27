import { useState } from 'react';
import { Activity, Clock } from 'lucide-react';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { HealthAreaSummary } from '@/features/platform/components/HealthAreaSummary';
import { HealthAvailability } from '@/features/platform/components/HealthAvailability';
import { HealthHistory } from '@/features/platform/components/HealthHistory';
import { HealthStateBanner } from '@/features/platform/components/HealthStateBanner';
import { LastReportSection } from '@/features/platform/components/LastReportSection';
import { useInstituteHealth } from '@/features/platform/hooks/useInstituteHealth';
import { applicationItems, databaseItems, httpItems, lastHourItems, serverItems } from '@/features/platform/lib/lastReportItems';
import { healthStateOf } from '@/features/platform/lib/instanceHealth';
import { formatAge, milliseconds, reportAgeSeconds, valueOrNoData } from '@/features/platform/lib/lastReportView';

const ROUTE_COLUMNS = [
  { id: 'route', header: 'Ruta', accessorFn: (route) => `${route.method} ${route.route}`, meta: { cardTitle: true } },
  { id: 'count', header: 'Pedidos', accessorFn: (route) => route.count, meta: { cardBlock: true }, cell: ({ row }) => <span className="tabular-nums">{valueOrNoData(row.original.count)}</span> },
  { id: 'errors4xx', header: '4xx', accessorFn: (route) => route.errors4xx, meta: { cardBlock: true }, cell: ({ row }) => <span className="tabular-nums">{valueOrNoData(row.original.errors4xx)}</span> },
  { id: 'errors5xx', header: '5xx', accessorFn: (route) => route.errors5xx, meta: { cardBlock: true }, cell: ({ row }) => <span className="tabular-nums">{valueOrNoData(row.original.errors5xx)}</span> },
  { id: 'p95Ms', header: 'p95', accessorFn: (route) => route.p95Ms, meta: { cardBlock: true }, cell: ({ row }) => <span className="tabular-nums">{milliseconds(row.original.p95Ms)}</span> },
];

function NeverReported() {
  return (
    <Card className="p-12">
      <EmptyState icon={Activity} title="Todavía no reportó" description="Cargá la credencial en el .env de esa instalación y reiniciá el backend. El primer reporte llega en un minuto." />
    </Card>
  );
}

function RoutesTable({ routes }) {
  return (
    <DataTable
      compact
      columns={ROUTE_COLUMNS}
      data={routes}
      getRowId={(route) => `${route.method} ${route.route}`}
      caption="Rutas con más tráfico"
      emptyState={<EmptyState title="Sin rutas" />}
      minWidth={520}
    />
  );
}

function ReportHeader({ report, ageSeconds, state }) {
  const health = healthStateOf(state);
  return (
    <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
      <Clock aria-hidden="true" className="size-4.5 text-ink-soft" />
      <h2 className="font-heading text-size-18 font-semibold text-ink">Último reporte hace {formatAge(ageSeconds)}</h2>
      <StatusPill tone={health.tone}>{health.label}</StatusPill>
      {report.appVersion && <StatusPill tone="neutral" icon={null}>Versión {report.appVersion}</StatusPill>}
      {report.partial && <StatusPill tone="warning">Reporte parcial</StatusPill>}
    </div>
  );
}

function LastReportBlocks({ health }) {
  const [now] = useState(() => Date.now());
  const { report, lastHour } = health.lastReport;
  const ageSeconds = reportAgeSeconds(report, now);
  const http = report.http;

  return (
    <div className="flex flex-col gap-4">
      <ReportHeader report={report} ageSeconds={ageSeconds} state={health.state} />
      <HealthStateBanner state={health.state} reasons={health.reasons} ageSeconds={ageSeconds} />
      <HealthAreaSummary report={report} state={health.state} />
      <h2 className="font-heading text-size-18 font-semibold text-ink">Detalle del último reporte</h2>
      <div className="grid gap-4 md:grid-cols-2">
        <LastReportSection title="Servidor" items={serverItems(report.host)} />
        <LastReportSection title="Base de datos" items={databaseItems(report.database)} />
        <LastReportSection title="Aplicación" items={applicationItems(report.jvm, report.app)} />
        <LastReportSection title="HTTP" items={httpItems(http)} />
      </div>
      {http.topRoutes?.length > 0 && <RoutesTable routes={http.topRoutes} />}
      {lastHour ? (
        <LastReportSection title="Última hora" items={lastHourItems(lastHour)} />
      ) : (
        <Card className="p-5 text-size-14 text-ink-soft">Todavía no hay datos de la última hora.</Card>
      )}
      <HealthAvailability availability7d={health.availability7dPercent} availability30d={health.availability30dPercent} />
      <HealthHistory events={health.recentEvents} />
    </div>
  );
}

export function InstituteHealthTab({ instituteId }) {
  const query = useInstituteHealth(instituteId);

  if (query.isLoading) {
    return (
      <div role="status" aria-label="Cargando la salud del instituto">
        <Skeleton className="h-64 w-full" />
      </div>
    );
  }
  if (query.isError) return <LoadErrorState error={query.error} onRetry={query.refetch} resource="la salud del instituto" />;
  if (!query.data?.lastReport?.report) return <NeverReported />;
  return <LastReportBlocks health={query.data} />;
}
