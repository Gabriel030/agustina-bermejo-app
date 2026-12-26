import { useState } from 'react';
import { Activity, Clock, TriangleAlert } from 'lucide-react';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { LastReportSection } from '@/features/platform/components/LastReportSection';
import { useInstituteLastReport } from '@/features/platform/hooks/useInstituteLastReport';
import { applicationItems, databaseItems, httpItems, lastHourItems, serverItems } from '@/features/platform/lib/lastReportItems';
import { formatAge, isReportStale, milliseconds, reportAgeSeconds, valueOrNoData } from '@/features/platform/lib/lastReportView';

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
      <EmptyState icon={Activity} title="Todavía no hay reportes" description="Esta instancia todavía no envió reportes de métricas" />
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

function ReportHeader({ report, ageSeconds }) {
  return (
    <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
      <Clock aria-hidden="true" className="size-4.5 text-ink-soft" />
      <h2 className="font-heading text-size-18 font-semibold text-ink">Último reporte hace {formatAge(ageSeconds)}</h2>
      {report.appVersion && <StatusPill tone="neutral" icon={null}>Versión {report.appVersion}</StatusPill>}
      {report.partial && <StatusPill tone="warning">Reporte parcial</StatusPill>}
    </div>
  );
}

function LastReportBlocks({ data }) {
  const [now] = useState(() => Date.now());
  const { report, lastHour } = data;
  const ageSeconds = reportAgeSeconds(report, now);
  const stale = isReportStale(report, now);
  const http = report.http;

  return (
    <div className="flex flex-col gap-4">
      <ReportHeader report={report} ageSeconds={ageSeconds} />
      {stale && (
        <Notice tone="warning" icon={TriangleAlert} role="status">
          Sin reporte hace {formatAge(ageSeconds)}; los datos son del último reporte
        </Notice>
      )}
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
    </div>
  );
}

export function InstituteHealthTab({ instituteId }) {
  const query = useInstituteLastReport(instituteId);

  if (query.isLoading) {
    return (
      <div role="status" aria-label="Cargando el último reporte">
        <Skeleton className="h-64 w-full" />
      </div>
    );
  }
  if (query.isError) return <LoadErrorState error={query.error} onRetry={query.refetch} resource="el último reporte" />;
  if (!query.data?.report) return <NeverReported />;
  return <LastReportBlocks data={query.data} />;
}
